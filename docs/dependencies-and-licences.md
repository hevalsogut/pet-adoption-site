# Dependencies, licences and external services

Course guide, section 15: "relevant licenses and external dependencies are documented". Recorded for PET-78 on 25 December 2026, from `main` at `f0c9c35`.

## The project's own licence

The repository has no open-source licence file. The code is a course submission by Heval Söğüt, Veli Ünüşdü and Hasan, and no one else is given the right to reuse it. The team confirms this in the review of PET-78. If the team later chooses an open-source licence, it is added as a `LICENSE` file and recorded here.

## Direct Maven dependencies

Versions are managed by the Spring Boot parent `3.5.16` unless the `pom.xml` sets them. The full list, with 119 dependencies including transitive ones, is in [`third-party-licences.txt`](third-party-licences.txt). It was generated with the `license-maven-plugin`, so it can be produced again with one command.

| Dependency | Version | Scope | Licence | Used for |
| --- | --- | --- | --- | --- |
| `spring-boot-starter-web`, `-security`, `-validation`, `-data-jpa`, `-actuator` | 3.5.16 | compile | Apache 2.0 | REST API, authentication, input validation, persistence, `/actuator/health` |
| `springdoc-openapi-starter-webmvc-ui` | 2.8.17 | compile | Apache 2.0 | Swagger UI and the OpenAPI description |
| `flyway-core`, `flyway-database-postgresql` | 11.7.2 | compile | Apache 2.0 | Database migrations V1 to V9 |
| `postgresql` (JDBC driver) | 42.7.11 | runtime | BSD-2-Clause | Connection to PostgreSQL 16 |
| `spring-boot-starter-test`, `spring-security-test` | 3.5.16, 6.5.11 | test | Apache 2.0 (JUnit 5, Mockito, AssertJ: EPL 2.0, MIT, Apache 2.0) | Unit, integration and acceptance tests |
| `h2` | 2.3.232 | test | MPL 2.0 or EPL 1.0 | In-memory database for tests only |
| `jacoco-maven-plugin` (build plugin) | 0.8.16 | build | EPL 2.0 | Coverage report in CI |

## Licences in the full list

Of the 119 dependencies (91 compile or runtime, 28 test), almost all are Apache 2.0, MIT, BSD or EPL. These have weak copyleft or none:

| Dependency | Licence | How it is used |
| --- | --- | --- |
| Hibernate ORM `hibernate-core` 6.6.53 | LGPL 2.1 or later | Unmodified library, through Spring Data JPA |
| Logback `logback-classic`, `logback-core` 1.5.34 | EPL 2.0 or LGPL 2.1 | Unmodified library, Spring Boot's default logging |
| Jakarta Annotations 2.1.1, Jakarta Transaction 2.0.1 | EPL 2.0 or GPL 2 with Classpath Exception | Unmodified API libraries |
| H2 2.3.232 | MPL 2.0 or EPL 1.0 | Tests only; not in the application image |

No dependency's source code was changed or copied into the project. The application image is pushed only to the project's own GitHub Container Registry, and it is not offered to anyone outside the course.

## Container images

| Image | Where | Licence |
| --- | --- | --- |
| `eclipse-temurin:21-jdk` | Build stage of the `Dockerfile`, and local Maven runs | GPL 2 with Classpath Exception (OpenJDK) |
| `eclipse-temurin:21-jre` | Runtime stage of the `Dockerfile` | GPL 2 with Classpath Exception (OpenJDK) |
| `postgres:16` | `compose.yaml`, local and test environments | PostgreSQL Licence |

## CI actions

| Action | Version | Licence |
| --- | --- | --- |
| `actions/checkout` | v7 | MIT |
| `actions/setup-java` | v6 | MIT |
| `actions/upload-artifact` | v7 | MIT |
| `docker/login-action` | v4 | Apache 2.0 |

## External services

| Service | Used for | Access for assessment |
| --- | --- | --- |
| GitHub (repository, pull requests, Actions, Container Registry) | Code, reviews, CI and the release image | Private repository. The instructor needs read access (PET-55). Exported by [`scripts/export-evidence.sh`](../scripts/export-evidence.sh). |
| Jira Cloud (`hevalsogut.atlassian.net`, project PET) | Kanban board, cards and their history | The instructor needs access, or the export described in [evidence-archive.md](evidence-archive.md) |
| Claude Code, Codex | AI assistance | Recorded in the [AI log](ai-assistance.md) |

No external service is called by the application at runtime. All accounts and records in the seed data are synthetic.
