# Online Pet Adoption Site

A web application for finding and adopting pets online.

This is a team project (3 members) for the Software Engineering course. It is built with Java 21 and Spring Boot. Work is tracked on a Kanban board in Jira (project key `PET`).

The [architecture description](docs/architecture.md) explains the layers, the REST interface, the main design decisions and how the tools (Jira, GitHub, GitHub Actions, Maven, Docker, GHCR) work together.

## Run with Docker

Requirements: Docker with Docker Compose (for example Docker Desktop). Run these commands from the repository root.

For a source-based test of release candidate 1, check out `v1.0.0-rc1` before running Compose:

```sh
git checkout v1.0.0-rc1
```

### Quick smoke test

1. Build the checked-out source locally and start the app and PostgreSQL:

   ```sh
   docker compose up -d --build
   docker compose ps
   ```

   The first build downloads dependencies and may take a few minutes. Wait for both services to show as running and for the database to show as healthy.
2. Open [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) in a browser. Expect `{"status":"UP"}`. From a terminal, use `curl http://localhost:8080/actuator/health` on macOS or Linux, or `curl.exe http://localhost:8080/actuator/health` in Windows PowerShell. If the endpoint does not respond yet, retry after startup or inspect `docker compose logs --tail 50 app`. Use the health response to confirm readiness even if the startup message is absent.
3. Open [Swagger UI](http://localhost:8080/swagger-ui.html). Select **Authorize**, enter a [synthetic account](#login-and-api-documentation), and execute `GET /api/me`. Expect HTTP 200 and the username and role for that account.

If you change `APP_PORT`, use that port for both links. When finished, run `docker compose down` to stop the services and keep the database volume. Run `docker compose down -v` only if you also want to delete the local test data.

### Configuration

The app reads its settings from environment variables. `compose.yaml` passes them in. Every value has a development default, and you can override it in your shell or in a `.env` file next to `compose.yaml`. Copy [`.env.example`](.env.example) to `.env` if you want to override the defaults. For a default setup, no file is required. Keep local passwords in the ignored `.env` file.

| Variable | Default | Used for |
| --- | --- | --- |
| `DB_NAME` | `petadoption` | Database name |
| `DB_USERNAME` | `petadoption` | Database user |
| `DB_PASSWORD` | `petadoption` | Database password. Set your own outside development. |
| `DB_PORT` | `5433` | Database port on your machine. 5433 avoids a PostgreSQL that is already installed on 5432. |
| `APP_PORT` | `8080` | App port on your machine |
| `APP_VERSION` | `local` | Tag of the built image, `pet-adoption:<APP_VERSION>` |
| `JAVA_TOOL_OPTIONS` | `-Xmx512m` | JVM flags |

Inside Compose the app connects to PostgreSQL at `db:5432` on the Docker network. A host process such as `spring-boot:run` connects to `localhost:5433` by default. If you change the published `DB_PORT`, set `DB_URL` for host processes to match. The internal port stays `5432`.

The image can also be built without Compose: `docker build -t pet-adoption .`. The `Dockerfile` does not run the tests, because CI runs them first.

### Releases and the test environment

A tag `v<major>.<minor>.<patch>` on `main` starts `.github/workflows/release.yml`. The workflow builds the versioned image, deploys it to the test environment with Docker Compose, smoke tests `/actuator/health`, and then publishes the image to GitHub Container Registry. To deploy a version by hand, run `scripts/deploy-test.sh <version>`. A release candidate uses `v<major>.<minor>.<patch>-rc<number>`. Release, deployment and rollback steps are in [docs/deployment.md](docs/deployment.md), backup and restore in [docs/recovery.md](docs/recovery.md).

For the independent README setup test, use the tagged source and the [quick smoke test](#quick-smoke-test) above. This builds `pet-adoption:local` from that Git revision.

To run the published RC image instead, use the [registry login and deployment guide](docs/deployment.md#3-deploy-a-released-version-by-hand). From Git Bash on Windows or a shell on macOS or Linux, run `scripts/deploy-test.sh 1.0.0-rc1` after logging in. The script uses `ghcr.io/hevalsogut/pet-adoption-site:1.0.0-rc1` and checks the test app on port `8180`.

## Run for development

Requirements: JDK 21 and Docker. Maven is not needed; the Maven wrapper downloads it.

```
./mvnw verify            # build and run the tests (Windows: mvnw.cmd verify)
docker compose up -d db  # start only PostgreSQL 16 on localhost:5433
./mvnw spring-boot:run   # start the app on http://localhost:8080
```

Start only `db` here. If the app container is also running, it already uses port 8080. Stop it with `docker compose stop app`.

## Login and API documentation

- The API uses HTTP Basic login. `/actuator/health` and the API documentation are public; every other request needs a login.
- Swagger UI: http://localhost:8080/swagger-ui.html. Press **Authorize** and enter one of the accounts below. `GET /api/me` shows who you are logged in as.
- Users are stored in the `app_user` table with BCrypt-hashed passwords. Migration `V2__create_app_user_table.sql` seeds three synthetic accounts, one per role (no real data):

  | Username | Password | Role |
  | --- | --- | --- |
  | `applicant` | `applicant` | APPLICANT |
  | `staff` | `staff` | STAFF |
  | `manager` | `manager` | MANAGER |

  These passwords are for development and testing only.
- A request without valid login gets `401`. A logged-in user whose role is not allowed gets `403`. Restrict an endpoint to roles with `@PreAuthorize`, for example `@PreAuthorize("hasRole('MANAGER')")`.
- Exception: for an endpoint that takes a validated request body (`@Valid`), put the role rule in `SecurityConfig` instead. Spring validates the body before `@PreAuthorize` runs, so a forbidden user would get `400` instead of `403`.

## API

| Method and path | Roles | Result |
| --- | --- | --- |
| `POST /api/animals` | Staff, Manager | `201` with the new animal, which starts as `AVAILABLE` |
| `PUT /api/animals/{id}` | Staff, Manager | `200` with the updated animal. The status does not change. Unknown id: `404` |
| `POST /api/animals/{id}/unavailable` | Staff, Manager | `200`. Changes an `AVAILABLE` animal to `UNAVAILABLE`. Body: `{"reason": "..."}` (required) |
| `POST /api/animals/{id}/available` | Staff, Manager | `200`. Changes an `UNAVAILABLE` animal back to `AVAILABLE`. Body: `{"reason": "..."}` (required) |
| `POST /api/applications` | Applicant | `201` with the new application, which starts as `SUBMITTED`. Body: `{"animalId": 1}`. The animal must be `AVAILABLE`, and you must not already have an open application (`SUBMITTED`, `IN_REVIEW` or `APPROVED`) for it; otherwise `409` and nothing is saved. Unknown animal: `404` |
| `POST /api/applications/{id}/withdraw` | Applicant (own only) | `200` with the application, now `WITHDRAWN`, and the reason as its `statusReason`. Body: `{"reason": "Moving abroad"}` (required, at most 500 characters; otherwise `400`). Only from `SUBMITTED` or `IN_REVIEW`; any other status: `409` and nothing changes. Unknown id, or an application of another applicant: `404`. The animal does not change. After withdrawing, you can apply for the same animal again |
| `GET /api/applications/mine` | Applicant | `200` with your own applications, newest first. Each has `id`, `animalId`, `status`, `statusReason` (why it has that status, for example the closing reason `animal placed`; `null` while `SUBMITTED`) and `submittedAt`. Other applicants' applications are never listed |
| `GET /api/applications/{id}` | Applicant (own only), Staff, Manager | `200` with the application. Staff and Managers also see `homeCheck` if recorded. Unknown id, or an application of another applicant: `404` |
| `POST /api/applications/{id}/review` | Staff, Manager | `200`. Moves a `SUBMITTED` application to `IN_REVIEW`. No body. Any other status: `409` and nothing changes. Unknown id: `404` |
| `PUT /api/applications/{id}/home-check` | Staff, Manager | `200` with the application and the latest `homeCheck`. Body: `{"result":"PASSED","note":"Secure garden"}`. Result must be `PASSED` or `FAILED` and note must be nonblank and at most 500 characters. Only allowed in `IN_REVIEW`. Unknown id: `404`, wrong state: `409`. Recording or replacing a check leaves the status and status history unchanged. |
| `POST /api/applications/{id}/approve` | Staff, Manager | `200` with the application decision. A reason and a recorded `PASSED` home check are required. The application must be `IN_REVIEW`. Approval moves it to `APPROVED` and puts or keeps the animal `ON_HOLD`. Missing or failed check: `409` without changes. |
| `POST /api/applications/{id}/reject` | Staff, Manager | `200` with the application decision. From `IN_REVIEW`, records a reason and changes the application to `REJECTED`. Rejection does not require a home check. |
| `POST /api/applications/{id}/finalize` | Manager | `200` with `id`, `status` (`FINALIZED`), `animalId` and `animalStatus` (`ADOPTED`). No body. The application must be `APPROVED` and its animal `ON_HOLD`; otherwise `409` and the statuses stay unchanged. A second finalization attempt also writes a separate audit record. The application gets the reason `Adoption completed`, and every other open application for the animal (`SUBMITTED`, `IN_REVIEW` or `APPROVED`) becomes `CLOSED` with the reason `animal placed`, which its applicant sees in their list. All changes and their history entries are saved in one transaction. Unknown id: `404` |
| `GET /api/applications/{id}/history` | Applicant (own only), Staff, Manager | `200` with the status changes of the application, newest first. Each has `id`, `previousStatus` (`null` for the submission), `newStatus`, `actorId`, `occurredAt` and `reason`. Staff and Managers also see `actorUsername`, the username of the person who acted. Unknown id, or an application of another applicant: `404` |
| `GET /api/animals/{id}/history` | Staff, Manager | `200` with the status changes of the animal, newest first, with the same fields including `actorUsername`. Unknown id: `404` |

Status changes follow the [animal state model](docs/models/animal-state.puml). A change that it does not allow returns `409` and changes nothing. Only Staff and Managers see the reason (`statusReason`), because it can contain health details.

Invalid input returns `400` with a problem response (RFC 9457). Its `errors` field names each invalid field, for example `{"name": "is required"}`.

## Database

- The app uses PostgreSQL 16 with Spring Data JPA. Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` to use another database. The defaults match the `db` service in `compose.yaml`.
- Tests run against in-memory H2 (`src/test/resources/application-test.properties`), so they need no database server. Maven turns on the `test` profile. When you run a test from your IDE, add `-Dspring.profiles.active=test` to its run configuration.
- Flyway creates and changes the schema from `src/main/resources/db/migration`. To change the schema, add a new file `V<n>__description.sql`. Never edit a migration that is already merged.

## Working rules

- No direct pushes to `main`.
- Every change merges through a pull request approved by another member. The author never approves their own pull request.
- The CI pipeline (`.github/workflows/ci.yml`) runs `./mvnw -B verify` on every pull request into `main` and on every push to `main`. It must be green before merging.
- GitHub branch protection is not available on our free private repository. These rules are enforced by review, not by GitHub.
- How a CI failure is diagnosed and fixed: [docs/ci-failure.md](docs/ci-failure.md) (PET-76, a controlled failure exercise).
- A card is Done only when it meets the [Definition of Done](docs/kanban-policies.md#definition-of-done).
- Generative AI use is stated in each pull request and recorded in the [AI assistance log](docs/ai-assistance.md) (PET-77).

## Progress reports

- [Week 3 integrated progress report](docs/reports/2026-12-18-week-3-progress.md) (18 December 2026)
- Weekly flow reports: [docs/metrics/reports/](docs/metrics/reports/)
- [Risk register](docs/risks.md)
- [Final demo script](docs/demo/final-demo.md) (PET-55)

## How we work

All work starts from a Jira card. See [docs/kanban-policies.md](docs/kanban-policies.md) for the board rules.

### Branch names

```
PET-<n>-short-name
```

`<n>` is the Jira card number. Use lowercase words joined by `-`. Example: `PET-14-health-endpoint`.

### Commit messages

Every commit message starts with the Jira key, a colon and a short summary:

```
PET-14: add health endpoint
```

### Pull requests

- Open a pull request into `main` and fill in the template.
- Start the title with the Jira key.
- Move the Jira card to In Review.
