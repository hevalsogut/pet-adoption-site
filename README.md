# Online Pet Adoption Site

A web application for finding and adopting pets online.

This is a team project (3 members) for the Software Engineering course. It is built with Java 21 and Spring Boot. Work is tracked on a Kanban board in Jira (project key `PET`).

## How we work

- All work starts from a Jira card. See [docs/kanban-policies.md](docs/kanban-policies.md) for the board rules.
- Nobody pushes to `main`. Every change goes through a pull request and needs 1 approval from another member.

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
