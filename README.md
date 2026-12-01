# Online Pet Adoption Site

A web application for finding and adopting pets online.

This is a team project (3 members) for the Software Engineering course. It is built with Java 21 and Spring Boot. Work is tracked on a Kanban board in Jira (project key `PET`).

## Run locally

Requirements: JDK 21. Maven is not needed; the Maven wrapper downloads it.

```
./mvnw verify          # build and run the tests (Windows: mvnw.cmd verify)
./mvnw spring-boot:run # start the app on http://localhost:8080
```

Health check: `GET http://localhost:8080/actuator/health` returns `{"status":"UP"}`.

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
