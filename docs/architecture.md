# Architecture

PET-75. This document describes how the Online Pet Adoption Site is built and delivered. It covers the layers and their responsibilities, the REST interface, the main design decisions with their trade-offs, and how the tools work together. The requirements are in the [SRS](SRS.md), the behaviour models in [models](models/README.md) and the release steps in [deployment](deployment.md).

## Overview

The system is a single Spring Boot 3.5 application (Java 21) with a REST API, backed by PostgreSQL 16. There is no separate front end: the users of the course MVP work through Swagger UI or any HTTP client. The application runs as one Docker container next to a PostgreSQL container, started with Docker Compose.

```mermaid
flowchart LR
    client["Applicant, Staff, Manager<br/>(Swagger UI or HTTP client)"]
    subgraph app["Spring Boot application (container app, port 8080)"]
        sec["Security filter chain<br/>HTTP Basic, roles"]
        ctl["Controllers<br/>REST endpoints"]
        svc["Services<br/>rules and transactions"]
        hist["Status history<br/>StatusHistoryService"]
        repo["Repositories<br/>Spring Data JPA"]
    end
    db[("PostgreSQL 16<br/>schema by Flyway")]
    client -- "HTTP/JSON + Basic auth" --> sec --> ctl --> svc
    svc --> hist --> repo
    svc --> repo --> db
```

The code is organised by feature, not by layer. Each package holds the controllers, services, entities and repositories of one part of the domain:

| Package | Domain | Requirements |
| --- | --- | --- |
| `animal` | Animal records and availability | FR-01, FR-02 |
| `application` | Adoption applications: submission, review, decisions, finalization, withdrawal | FR-03 to FR-07 |
| `history` | Status history of animals and applications | FR-08 |
| `security` | User accounts, roles, the signed-in user | FR-09 |
| `web`, `config` | Error responses and the OpenAPI description | NFR-03 |

## Layers and responsibilities

| Layer | Classes (examples) | Responsibility | Must not |
| --- | --- | --- | --- |
| Security | `SecurityConfig`, `DatabaseUserDetailsService`, `SignedInUser` | Authenticates every request with HTTP Basic against the `app_user` table (BCrypt hashes). Returns 401 without valid credentials and 403 for a role that is not allowed. Makes the signed-in account available to services. | Contain business rules. |
| Controller | `AnimalController`, `ApplicationController`, `ApplicationDecisionController`, `ApplicationFinalizationController`, `StatusHistoryController` | Maps HTTP to service calls: paths, role rules (`@PreAuthorize`), request validation (`@Valid`), response records and the OpenAPI annotations. | Open transactions, change entities or read the database directly. |
| Service | `AnimalService`, `ApplicationService`, `ApplicationDecisionService`, `ApplicationFinalizationService`, `ApplicationQueryService` | One public method per use case, each in one transaction (`@Transactional`). Loads and locks the rows it changes, checks ownership and business rules, and makes every status change through the history service. | Know about HTTP, except for `ResponseStatusException` with 404. |
| Status history | `StatusHistoryService`, `StatusHistoryReader` | The only way to change a status. Applies the state model (`canChangeTo` on `AnimalStatus` and `ApplicationStatus`), then writes a `status_change` row with the old and new status, actor, time and reason. Reads history newest first, with owner-only access for Applicants. | Run outside a transaction: it uses `Propagation.MANDATORY`. |
| Domain model | `Animal`, `AdoptionApplication`, `AnimalStatus`, `ApplicationStatus`, `StatusChange` | JPA entities and the state models. `changeStatus` refuses a transition the model does not allow, so an invalid state cannot be saved. | Depend on services or the web layer. |
| Repository | `AnimalRepository`, `AdoptionApplicationRepository`, `StatusChangeRepository`, `UserAccountRepository` | Spring Data JPA queries, including `findByIdForUpdate` (a `SELECT ... FOR UPDATE` row lock). | Contain rules. |
| Error handling | `ApiExceptionHandler` | Turns exceptions into RFC 9457 problem responses: validation errors 400 with the invalid fields, unknown animal 404, forbidden transitions and duplicates 409. | |
| Database | `src/main/resources/db/migration` (V1 to V6) | Flyway creates and changes the schema at start-up. Check constraints repeat the status values, and foreign keys link applications, animals, users and history. | Be changed by Hibernate (`ddl-auto=validate`). |

### A request through the layers

Approving an application (`POST /api/applications/{id}/approve`, FR-05):

1. The security filter chain authenticates the user and checks the URL rule: only Staff and Managers may call it, otherwise 403 before the body is read.
2. `ApplicationDecisionController` validates the body (`reason` is required) and calls `ApplicationDecisionService.approve`.
3. The service starts a transaction and locks the application row and then the animal row.
4. Through `StatusHistoryService`, it changes the application to Approved and the animal to On Hold. Each change is checked against the state model and written to `status_change` with the signed-in user as actor.
5. A forbidden transition throws. `ApiExceptionHandler` returns 409, and the transaction rolls back, so neither status nor history changes. Otherwise the transaction commits and the controller returns 200.

## REST interface

All endpoints are under `/api`, take and return JSON, and need HTTP Basic credentials. Swagger UI at `/swagger-ui.html` and the health check at `/actuator/health` are public. The [README](../README.md#api) describes each request and response in detail.

| Endpoint | Roles | Use case | Requirement |
| --- | --- | --- | --- |
| `GET /api/me` | Any signed-in user | Who am I, with which role | FR-09 |
| `GET /api/animals`, `GET /api/animals/{id}` | Applicant (Available only), Staff, Manager | Browse animals, optionally by status | FR-01 |
| `POST /api/animals`, `PUT /api/animals/{id}` | Staff, Manager | Create and edit an animal | FR-01 |
| `POST /api/animals/{id}/unavailable`, `/available` | Staff, Manager | Change availability with a reason | FR-02 |
| `POST /api/applications` | Applicant | Apply for an Available animal | FR-03 |
| `GET /api/applications/mine` | Applicant | List your own applications | FR-04 |
| `GET /api/applications/{id}` | Applicant (own only), Staff, Manager | Read one application | FR-04 |
| `POST /api/applications/{id}/withdraw` | Applicant (owner) | Withdraw with a reason | FR-04 |
| `POST /api/applications/{id}/review` | Staff, Manager | Start the review | FR-05 |
| `POST /api/applications/{id}/approve`, `/reject` | Staff, Manager | Decide with a reason | FR-05 |
| `POST /api/applications/{id}/finalize` | Manager | Complete the placement | FR-06 |
| `GET /api/applications/{id}/history` | Applicant (own only), Staff, Manager | Status history of an application. `actorUsername` for Staff and Managers only (CHG-3) | FR-08 |
| `GET /api/animals/{id}/history` | Staff, Manager | Status history of an animal, with `actorUsername` | FR-08 |

Status codes are the same across the interface: 200 or 201 on success, 400 for invalid input, 401 without credentials, 403 for a role that is not allowed, 404 for an unknown id (and for another applicant's application), and 409 for a change the state model or a business rule does not allow. A 4xx response never changes data.

## Design decisions

### D1. Pessimistic row locks for status changes

**Context.** Two people can change the same application or animal at the same time: two Staff members decide on one application, an applicant withdraws while Staff approve, or two Managers finalize competing applications for one animal (FR-07). Each change reads the current status, checks the state model and writes the new status. Without control, both requests can read the same old status and both succeed.

**Decision.** Every service method that changes a status first loads the row with `findByIdForUpdate` (`PESSIMISTIC_WRITE`, `SELECT ... FOR UPDATE`). The lock is held until the transaction ends. A second request on the same row waits, then checks its rules against the committed state. If its transition is no longer allowed, it gets 409, for example a second review start or finalizing an application that is already Finalized. If it is still allowed, it succeeds: approving a second application for an animal that is already On Hold keeps the hold (`ApplicationApprovalEndpointTests.aSecondApprovalOnTheSameAnimalKeepsItsExistingHold`).

**Lock order.** Finalizing A also closes B (PET-44), so finalization locks more than one application. With the earlier order (application, then animal), "finalize A" would hold the animal and wait for B while "approve B" holds B and waits for the animal: a deadlock, which the database ends by aborting one transaction with an error instead of the expected 409. Since PET-44, approval and finalization lock **the animal first, then the applications in id order**. They read the application's animal id with a scalar query (`findAnimalIdById`) so that no application is loaded before it is locked. The paths that lock a single row (submission locks the animal; review start, withdrawal, rejection and the home check lock one application) cannot take part in a cycle. `FinalizationLockOrderConcurrencyTests` races "finalize A" against "approve B" for ten rounds; with the earlier order put back, the database reported "Deadlock detected" and the test failed in three runs out of three.

| Alternative | For | Against |
| --- | --- | --- |
| **Pessimistic lock (chosen)** | The second request is checked against the real current state, so it gets the same answer as a sequential request, with no extra code path. Simple to test (`ApplicationReviewConcurrencyTests`, `AnimalConcurrencyTests`). | Requests on the same row wait for each other. Every path that locks more than one row must follow the same order (above). Every write path must remember to use `findByIdForUpdate`. |
| Optimistic locking (`@Version`) | Detects a stale animal update even when the writer did not take the explicit lock. | A stale writer fails when Hibernate checks the version. The API returns 409 and the transaction rolls back. Requires a version column. |
| Database constraints only | The database guarantees the rule even for direct SQL. | Covers only rules that fit a constraint, such as one Finalized application per animal. It cannot express transitions. |

**Trade-off.** We accept short waits on one row, which is fine at shelter scale (NFR-02 measures it), and the discipline of one lock order. In exchange, a concurrent request behaves exactly like a sequential one. The other two are added where they help. PET-45 enforces one Finalized application per animal with a database constraint. PET-46 adds the `Animal` version column (Flyway V9) and verifies that a stale animal edit cannot overwrite a committed change. The API-level race test sends two finalizations together and verifies one 200 and one 409. Normal finalization still serializes on the animal lock, so the losing request observes the committed placement and writes only the PET-45 rejection audit.

### D2. Role rules in `SecurityConfig` for requests with a body, `@PreAuthorize` otherwise

**Context.** FR-09 requires 401 without credentials and 403 for a role that lacks permission. Spring can check roles in two places: URL rules in the security filter chain (`SecurityConfig`) or annotations on the controller method (`@PreAuthorize`). The order matters. Spring validates the request body (`@Valid`) before a method annotation is checked, so a forbidden user sending an invalid body would get 400 instead of 403 and learn about the validation rules.

**Decision.** Write endpoints that take a body (create and edit animals, change availability, submit, withdraw, approve, reject) get their role rule in `SecurityConfig`. Endpoints without a body (review, finalize, all reads) use `@PreAuthorize` on the controller, next to the OpenAPI description.

| Alternative | For | Against |
| --- | --- | --- |
| All rules in `SecurityConfig` | One place for every rule. Always 403 before validation. | The rules are far from the endpoints, and URL patterns are easy to get wrong when a path changes. |
| All rules in `@PreAuthorize` | The rule is visible on the endpoint and in its documentation. | A forbidden user with an invalid body gets 400, not 403 (FR-09). |
| **Split by "has a body" (chosen)** | Always 403 for a forbidden role. Most rules stay next to the endpoint. | Two places to look. A new endpoint with a body needs a rule in `SecurityConfig`, which a reviewer has to check. |

**Trade-off.** Correct status codes matter more than having one place. The risk of a forgotten rule is covered by the tests: `SecurityTests` checks 401 and 403 in general, and each endpoint test class checks that the roles without permission get 403 and change nothing.

### D3. Status history written in the same transaction

**Context.** FR-08 requires an entry for every committed status change, and none for a change that failed.

**Decision.** `StatusHistoryService` is the only way to change a status, and it uses `Propagation.MANDATORY`: it refuses to run without the caller's transaction. The status change and its history row are committed or rolled back together. The tests for D1 show this: after a 409, there is no history row.

**Alternatives considered.** Database triggers would also catch direct SQL, but the actor and reason are not available in the database, and triggers are harder to test. Application events after commit (`@TransactionalEventListener`) would decouple the history, but an entry can be lost if the process stops between the commit and the event. Same-transaction writing is the simplest way to guarantee FR-08.

### D4. Flyway owns the schema

Flyway migrations (`V<n>__description.sql`) create and change the schema, and Hibernate only validates the entity mapping (`ddl-auto=validate`). This makes every schema change reviewable in a pull request and repeatable in every environment, and it allows check constraints that Hibernate would not generate. The cost is that each entity change needs a migration. A merged migration is never edited, and the team takes the next version number at merge time.

## Deployment view

| Environment | How it runs | Ports (host) | Data |
| --- | --- | --- | --- |
| Development | `docker compose up -d db`, then the app from the IDE or `./mvnw spring-boot:run` | App 8080, PostgreSQL 5433 | Local volume, synthetic seed users |
| Tests (`mvn verify`) | In-memory H2 database in PostgreSQL mode (`application-test.properties`), with the same Flyway migrations | None | Created per test run |
| Test environment | `scripts/deploy-test.sh <version>`: Compose project `pet-adoption-test` with a released image | App 8180, PostgreSQL 5434 | Synthetic only |

The image is built by a two-stage `Dockerfile`: the JDK stage builds the jar, and the JRE stage runs it as a non-root user. Configuration comes only from environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JAVA_TOOL_OPTIONS`), so the same image runs in every environment.

## Toolchain integration

| Tool | What it does here | Input | Output and next step |
| --- | --- | --- | --- |
| **Jira** (project `PET`) | Kanban board: cards with acceptance criteria, due dates, WIP limits and flow metrics | Requirements and backlog | The card key (`PET-n`) is used in the branch name, commit messages and PR title |
| **GitHub** (repository) | Source code, branches `PET-n-short-name`, pull requests and reviews | Commits from a card's branch | A PR into `main` starts GitHub Actions. Merging needs an approval by another member (see the [Definition of Done](kanban-policies.md#definition-of-done)) |
| **GitHub Actions** (`ci.yml`) | CI on every PR into `main` and every push to `main` | The PR or `main` commit | Runs Maven with JDK 21. The `Build and test` check must be green to merge. Test and coverage reports are uploaded as artifacts |
| **Maven** (wrapper `mvnw`) | Builds the project and runs the lifecycle up to `verify` | `pom.xml`, sources, tests | Runs JUnit and JaCoCo, then produces the jar |
| **JUnit 5** (with Spring Boot Test, MockMvc) | Unit, endpoint, security and concurrency tests on H2 | Test classes | Surefire reports in `target/surefire-reports`. A failure fails the build |
| **JaCoCo** | Line and branch coverage of the tests | Test run | HTML and XML report in `target/site/jacoco`, published as the `jacoco-coverage` artifact and recorded in the weekly reports |
| **Docker** | Packages the application as an image | `Dockerfile` | A local image `pet-adoption:local`, or in a release `ghcr.io/hevalsogut/pet-adoption-site:<version>` |
| **Docker Compose** | Runs the app and PostgreSQL together, for development and the test environment | `compose.yaml`, `deploy/test.env` | A running environment. The smoke test checks `/actuator/health` |
| **GitHub Actions** (`release.yml`) | Releases a version | A tag `vX.Y.Z` on a commit of `main` | Runs `verify`, builds the image, deploys it with Compose, runs the smoke test (rolls back on failure), then pushes to GHCR |
| **GHCR** (GitHub Container Registry) | Stores released images | Image that passed the smoke test | `ghcr.io/hevalsogut/pet-adoption-site:<version>`, which `deploy-test.sh` can deploy again or roll back to |

How a change flows through the tools:

```mermaid
flowchart LR
    jira["Jira card PET-n<br/>In Progress"] --> branch["Branch PET-n-...<br/>commits 'PET-n: ...'"]
    branch --> pr["Pull request<br/>'PET-n: ...'"]
    pr --> ci["GitHub Actions CI<br/>Maven verify: JUnit + JaCoCo"]
    ci -- "green + approval" --> merge["Merge to main"]
    merge --> mainci["CI on main<br/>green"]
    mainci --> done["Card to Done"]
    mainci --> tag["Tag vX.Y.Z"]
    tag --> rel["Release workflow<br/>verify, Docker image"]
    rel --> test["Compose test environment<br/>smoke test, rollback"]
    test -- "smoke test passed" --> ghcr["GHCR image :X.Y.Z"]
```

1. A member moves a Ready card to In Progress and creates the branch `PET-n-short-name`. Every commit starts with `PET-n: `.
2. The pull request title starts with the key, its description links the card, and the card moves to In Review.
3. GitHub Actions runs `./mvnw -B verify`. Maven runs the JUnit tests and JaCoCo, and the reports are uploaded.
4. After an approval on the last commit and a green check, the author merges. CI runs again on `main`, and only when that run is green does the card move to Done (Definition of Done, item 4).
5. To release, a member tags a commit of `main`. The release workflow verifies it again, builds the image, deploys it to the Compose test environment and runs the smoke test. Only then does it push the image to GHCR. A failed smoke test rolls back to the previous version and publishes nothing.

Known limits: GitHub branch protection is not available on the free private repository, so the merge rules are enforced by review (see the [Definition of Done](kanban-policies.md#definition-of-done)). The release workflow accepts only `vX.Y.Z` tags so far; PET-52 extends it for the release candidate and fixes a known rollback defect in `deploy-test.sh`.
