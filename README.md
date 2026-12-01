# Online Pet Adoption Site

A web application for finding and adopting pets online.

This is a team project (3 members) for the Software Engineering course. It is built with Java 21 and Spring Boot. Work is tracked on a Kanban board in Jira (project key `PET`).

## Run locally

Requirements: JDK 21 and Docker. Maven is not needed; the Maven wrapper downloads it.

```
./mvnw verify          # build and run the tests (Windows: mvnw.cmd verify)
docker compose up -d   # start PostgreSQL 16 on localhost:5433
./mvnw spring-boot:run # start the app on http://localhost:8080
```

Health check: `GET http://localhost:8080/actuator/health` returns `{"status":"UP"}`.

## Database

- The app uses PostgreSQL 16 with Spring Data JPA. Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` to use another database; the defaults match `compose.yaml`.
- Tests run against in-memory H2 (`src/test/resources/application-test.properties`), so they need no database server. Maven turns on the `test` profile. When you run a test from your IDE, add `-Dspring.profiles.active=test` to its run configuration.
- Flyway creates and changes the schema from `src/main/resources/db/migration`. To change the schema, add a new file `V<n>__description.sql`. Never edit a migration that is already merged.

## Working rules

- No direct pushes to `main`.
- Every change merges through a pull request approved by another member. The author never approves their own pull request.
- The CI pipeline (`.github/workflows/ci.yml`) runs `./mvnw -B verify` on every pull request into `main` and on every push to `main`. It must be green before merging.
- GitHub branch protection is not available on our free private repository. These rules are enforced by review, not by GitHub.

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
