# Test coverage on main

Course guide, section 7: "Report line or branch coverage for the core business logic and state the scope and exclusions." Recorded for PET-78 on 25 December 2026.

## Source

- Revision: `main` at `f0c9c35` (merge of PR #66), the latest `main` on 25 December.
- CI run: [51831977935](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51831977935). `./mvnw -B verify` on JDK 21 ran 309 tests with 0 failures, 0 errors and 0 skipped.
- Report: the `jacoco-coverage` artifact of that run (JaCoCo 0.8.16, `jacoco.csv`). The numbers below were added up from it per package.

`v1.0.0` was tagged on 25 December at `5d1c10f`. Between `f0c9c35` and `5d1c10f` nothing changed in `src/`, `pom.xml`, the `Dockerfile` or `compose.yaml` (checked with `git diff --stat`), so these numbers also hold for the release.

## Scope

**Core business logic:** the `com.petadoption.animal`, `com.petadoption.application` and `com.petadoption.history` packages, 41 classes. They hold the rules from the Topic 16 guide: status transitions, staff-only decisions, the home check (CHG-1), competing applications, a single finalized placement, and the status history.

**Outside the core but measured:** `security` (accounts and sign-in), `web` (the error handler), `config`, and the `PetAdoptionApplication` main class. They are in the production total.

**Exclusions:** none. The `pom.xml` sets no JaCoCo excludes. Test code and the Flyway SQL migrations are not Java production classes, so JaCoCo does not measure them.

## Result

| Scope | Classes | Lines covered | Branches covered |
| --- | --- | --- | --- |
| **Core business logic** | 41 | **387/390 (99.2%)** | **111/116 (95.7%)** |
| `com.petadoption.animal` | 10 | 113/113 (100.0%) | 30/32 (93.8%) |
| `com.petadoption.application` | 26 | 200/200 (100.0%) | 65/66 (98.5%) |
| `com.petadoption.history` | 5 | 74/77 (96.1%) | 16/18 (88.9%) |
| `com.petadoption.security` | 7 | 54/55 (98.2%) | 4/6 (66.7%) |
| `com.petadoption.web` | 1 | 23/27 (85.2%) | 1/2 (50.0%) |
| `com.petadoption` and `config` | 2 | 2/4 (50.0%) | 0/0 |
| **All production code** | 51 | **466/476 (97.9%)** | **116/124 (93.5%)** |

The core scope is above the course's 80% line target. The week 3 progress report proposed 80% line and 70% branch coverage as the team's targets.

## What is not covered

| Class | Missed | Why |
| --- | --- | --- |
| `StatusChange` (history) | 2 lines, 1 branch | Not covered; still the same two lines as on 22 December |
| `StatusHistoryService` (history) | 1 line, 1 branch | Not covered; still the same line as on 22 December |
| `Animal`, `AnimalBrowseController`, `AdoptionApplication` | 1 branch each | One side of a condition is not tested |
| `ApiExceptionHandler` (web) | 4 lines, 1 branch | Handlers for errors the tests do not cause |
| `SignedInUser`, `UserAccount` (security) | 2 branches, 1 line | Outside the core |
| `PetAdoptionApplication` | 2 lines | The `main` method, which tests do not call |

## Trend

| Date | Revision | Tests | Core lines | Core branches | Source |
| --- | --- | --- | --- | --- | --- |
| 18 Dec | `eea6748` | 220 | 99.0% (287/290) | 93.9% (77/82) | [Week 3 progress report](reports/2026-12-18-week-3-progress.md) |
| 22 Dec | `933174d` | 300 | 99.2% (385/388) | 95.5% (105/110) | [19–21 December flow report](metrics/reports/2026-12-19.md#test-coverage-snapshot) |
| 25 Dec | `f0c9c35` | 309 | 99.2% (387/390) | 95.7% (111/116) | This page |

Coverage alone does not show that the tests check behaviour. The [fault injection checks](tdd/fault-injection.md) (PET-67, and PET-50 for SC-03) show that the tests fail when a rule is broken.
