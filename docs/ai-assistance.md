# AI assistance log

PET-77. The course guide ("Responsible use of assistance") asks us to record why we used generative AI, which outputs we adopted in requirements, tests, code or documentation, how we verified them, and what we corrected. This log covers the project from its start (28 November 2026) to 21 December 2026. Later use is added as described in [Keeping the log up to date](#keeping-the-log-up-to-date).

## Tools and who used them

| Member | Tool | Used for |
| --- | --- | --- |
| Hasan | Claude Code | CI/CD and delivery code, application code and tests, requirement change and meeting records, the Definition of Done, the architecture description, pull request reviews |
| Heval | Claude Code | Application code and tests, flow reports and the progress report, risk register, SRS specifications, card planning, pull request reviews, one simulated review |
| Veli | Codex | SRS drafting and edits, two simulated requirement reviews, application code and tests from 18 December |

No other generative AI tool appears in the commits, the pull requests or the review records.

## How we found the uses

- **Commits.** Claude Code adds a `Co-Authored-By: Claude` trailer. On `main` at `f20bbed`, `git log --grep="Co-Authored-By: Claude" -i` finds 59 such commits: 30 by Hasan and 29 by Heval. Codex adds no trailer, so none of Veli's commits has one.
- **Pull requests.** Pull request descriptions that mention Claude, Codex or AI: Hasan's #3 to #5, #10, #20 to #23, #31, #33, #34, #38, #39, #42 and #44; Heval's #8, #9, #14, #29, #30, #35, #37, #40, #41 and #46; Veli's #13, #36, #43, #47 and #48. #27 and #28 were opened by Veli, but all of their commits are Heval's and were written with Claude Code.
- **Review records.** [PET-24 review](reviews/2026-12-05-requirements-pre-review.md), [PET-60 review](reviews/2026-12-17-simulated-external-review.md) and [PET-26 review](reviews/2026-12-20-chg-1-review.md) name the AI tool that acted as the reviewer.
- **Progress report.** The [week 3 progress report](reports/2026-12-18-week-3-progress.md#ai-assistance-this-week) summarises the use up to 18 December.

## Principles

1. **The member is the author.** AI output is a draft. The member who commits it, or who posts the review, is responsible for it and checks it before it goes into a pull request.
2. **Verified before it is adopted.** Code and tests are verified by running them: the red run before the implementation (TDD), the green run, the full `./mvnw verify` and CI. Documents are checked against the code on `main`, Jira, GitHub or the source they quote. Numbers in reports are recalculated with a script.
3. **Reviewed by a person.** Every AI-assisted pull request is approved by another member before it is merged ([Definition of Done](kanban-policies.md#definition-of-done), item 3). The pull requests that missed this rule (#23, #31, and the last commit of #10) are listed as [exceptions](kanban-policies.md#exceptions) and were reviewed afterwards.
4. **Simulated roles are labelled.** When an AI tool plays a client or an external reviewer, the record says it is simulated and names the tool. Such a review is not independent if the same tool helped write what it reviews, and the record says so.
5. **Each member can explain the work submitted under their name.** Every member can explain, without the tool, what their pull requests change, why the design was chosen, and how it was tested. Before the defense, each member walks through their own cards (risk [R10](risks.md)). Heval and Veli confirm this statement by approving the pull request that adds this log.

## Log

Ordered by date. "Corrections" lists substantial changes to AI output that a test, a check or a reviewer found. Small wording fixes are not listed.

### Hasan (Claude Code)

| Date | Card (PR) | Purpose | Adopted | How it was verified | Corrections |
| --- | --- | --- | --- | --- | --- |
| 1 Dec | PET-14 ([#3](https://github.com/hevalsogut/pet-adoption-site/pull/3)) | Project skeleton | Spring Boot application, Maven wrapper, `HealthEndpointTests`, README build steps | `./mvnw verify` locally, then CI | The first skeleton used Spring Boot 4.2. The project proposal fixes Spring Boot 3, so it was changed to 3.5 (`d438790`). The Maven wrapper was made executable for Linux CI (`7c2904e`). |
| 1 Dec | PET-15 ([#4](https://github.com/hevalsogut/pet-adoption-site/pull/4)) | CI pipeline | `.github/workflows/ci.yml`, README working rules | The first CI run on the pull request passed | None |
| 1–2 Dec | PET-16 ([#5](https://github.com/hevalsogut/pet-adoption-site/pull/5)) | Database setup | PostgreSQL, JPA, Flyway V1, H2 test profile, Compose database | `./mvnw verify` (4 tests); the app was started against the Compose database | The app connected to a locally installed PostgreSQL on port 5432 instead of the Compose database. The Compose database moved to host port 5433 (`2d4be7f`). |
| 5 Dec | PET-39 ([#10](https://github.com/hevalsogut/pet-adoption-site/pull/10)) | Security and API documentation | HTTP Basic, `app_user` table (V2) with BCrypt seeds, Swagger UI, `GET /api/me` | `./mvnw verify` (17 tests), including `UserAccountRepositoryTests` and `SecurityTests` | None. The commit that moved the users to the `app_user` table came after Heval's approval; Veli reviewed it afterwards ([exceptions](kanban-policies.md#exceptions)). |
| 14 Dec | PET-35 ([#20](https://github.com/hevalsogut/pet-adoption-site/pull/20)) | Application entity and state model | `AdoptionApplication`, `ApplicationStatus`, V5 migration | Red commit `1a53e53` (did not compile), green `2cc4cf1`; 151 tests; V5 checked on PostgreSQL 16 | None |
| 14 Dec | PET-17 ([#21](https://github.com/hevalsogut/pet-adoption-site/pull/21)) | Packaging | Multi-stage Dockerfile, Compose with app and database, README "Run with Docker" | Built and run end to end with Docker Compose; `/actuator/health` returned UP | None |
| 14 Dec | PET-47 ([#22](https://github.com/hevalsogut/pet-adoption-site/pull/22)) | Status history | V6 `status_change` table, `StatusHistoryService` | Red `e873372`, green `9c47740`; integration tests for each rule | None |
| 14 Dec | PET-18 ([#23](https://github.com/hevalsogut/pet-adoption-site/pull/23)) | Release and test deployment | `release.yml`, `scripts/deploy-test.sh`, smoke test, rollback notes in `docs/deployment.md` | Release rehearsal on the pull request; manual deployment of 0.0.1 with a passing smoke test; first release v0.1.0 | Merged without a review. Veli's review afterwards found that `deploy-test.sh` calls `deploy` inside an `if`, where Bash ignores `set -e`, so a failed `docker compose up` can still pass the smoke test against the old container. This is a critical defect. The fix and a regression test are part of PET-52 (open). |
| 17 Dec | PET-25 ([#31](https://github.com/hevalsogut/pet-adoption-site/pull/31), [#33](https://github.com/hevalsogut/pet-adoption-site/pull/33)) | Requirement change CHG-1 | Change log entry, SRS 1.3 (FR-05, FR-11), updated models | Wording and impact checked against the code on `main` and the card; diagrams rendered and checked | Veli's review: the home check is a precondition, not an «include» in the use case model, and the change log called the change "planned". Fixed in #33. |
| 17 Dec | PET-59 ([#34](https://github.com/hevalsogut/pet-adoption-site/pull/34)) | Simulated client meeting record | Meeting notes drafted from the decisions Hasan made | Decisions checked against FR-05, FR-11 and the CHG-1 entry | Labelled as a role-play; no statement is presented as a real client's |
| 18 Dec | PET-43 ([#38](https://github.com/hevalsogut/pet-adoption-site/pull/38)) | Manager finalization | `POST /api/applications/{id}/finalize`, `ApplicationFinalizationService` | Red `e0bcf02` (13 of 15 failed), green `2b26f7d`; fault injection on the role rule ([evidence](tdd-evidence/PET-43-green.txt)) | Heval asked for the green record to say that the implementation was written with Claude Code, which explains the 56 seconds between the runs. Added by this card. The lock order was later changed in PET-44 (see PET-71). |
| 18 Dec | PET-65 ([#39](https://github.com/hevalsogut/pet-adoption-site/pull/39)) | Definition of Done | DoD in `docs/kanban-policies.md`, review exceptions | Review history of every merged pull request up to #38 checked on GitHub | Veli: a critical defect blocks Done, and release readiness is checked on a release candidate first (`d5a6dda`). Heval: the DoD applies from the merge of #39 (`1254a5a`). |
| 18–19 Dec | PET-75 ([#42](https://github.com/hevalsogut/pet-adoption-site/pull/42)) | Architecture description | `docs/architecture.md` | Endpoints, roles and decisions checked against the code | The first draft described the lock order "application, then animal", which deadlocks once PET-44 closes competing applications. Veli's review also split a table row and corrected a 409 claim. Fixed in `52e1f91`, which records the order PET-44 needs. |
| 18–21 Dec | Reviews of #36, #41 and #48 | Reading diffs, running the tests, drafting review comments | Review comments | Each finding was checked against the code before it was posted | In #41, the lock order "application, then animal" in FS-02 was found to deadlock (see Heval's PET-71 row) |
| 19 Dec | PET-76 ([#44](https://github.com/hevalsogut/pet-adoption-site/pull/44)) | CI failure exercise | Controlled fault, corrective commit, [`docs/ci-failure.md`](ci-failure.md) | The failed and the green CI runs are linked in the document | Labelled as a controlled failure, because no genuine failure had happened |
| 21 Dec | PET-63 ([#51](https://github.com/hevalsogut/pet-adoption-site/pull/51)) | Client meeting and workflow demo | Demo script; Claude Code played the shelter manager; meeting notes, open questions and change requests CHG-2 and CHG-3 | The demo ran on `main` twice (curl, then Swagger UI), and every step matched the script. Hasan accepted or changed each client position before it was recorded. | Labelled as an AI-played client. Claude Code declined to write notes for a meeting that had not taken place; the meeting was held as a role-play instead. |
| 21 Dec | PET-77 | This log | This file, the AI rule in the pull request template and the Kanban policies | Counts from `git log`; each row checked against the pull request, the commit or the review record it cites | None |
| 22 Dec | PET-73 | Requirement changes CHG-3 and CHG-2 | Change log entries and impact analysis, SRS 1.6, models, `actorUsername` in the history responses. Hasan chose CHG-3 and limited it to Staff and Managers. | Red `05004b2` (4 of 12 failed), green `b72706f`; 307 tests; fault injection on the Applicant rule ([evidence](tdd-evidence/PET-73-green.txt)); diagrams rendered and checked | Veli's review: the only recorded request for CHG-3 came from the simulated client. The change log now lists who observed, requested and confirmed what, and the limits of that record. |
| 22 Dec | PET-67 | Fault-injection check | [`docs/tdd/fault-injection.md`](tdd/fault-injection.md) and the saved test output | The concurrency test failed 3 of 3 times with the fault and passed 4 of 4 times with the correct code; 13 sequential tests did not notice the fault | None |

### Heval (Claude Code)

| Date | Card (PR) | Purpose | Adopted | How it was verified | Corrections |
| --- | --- | --- | --- | --- | --- |
| 3 Dec | PET-23 ([#8](https://github.com/hevalsogut/pet-adoption-site/pull/8)), PET-29 ([#9](https://github.com/hevalsogut/pet-adoption-site/pull/9)) | Risk register, week 1 flow report | `docs/risks.md`, first flow report | #9: numbers checked against the Jira card history | None recorded |
| 9 Dec | PET-31 ([#14](https://github.com/hevalsogut/pet-adoption-site/pull/14)), PET-32 ([#15](https://github.com/hevalsogut/pet-adoption-site/pull/15)) | Animal entity, create and edit | `Animal`, V3 migration, `POST`/`PUT /api/animals`, `ApiExceptionHandler` | Repository tests on the real migrations; endpoint tests; CI | None recorded |
| 13 Dec | PET-30 ([#18](https://github.com/hevalsogut/pet-adoption-site/pull/18)), PET-34 ([#19](https://github.com/hevalsogut/pet-adoption-site/pull/19)) | Bottleneck analysis, animal status rules | Analysis document; status transitions and the Unavailable flag | `./mvnw clean verify` (90 tests); all 16 status pairs tested; the concurrency test fails when the row lock is removed | None recorded |
| 17 Dec | PET-36 ([#27](https://github.com/hevalsogut/pet-adoption-site/pull/27)), PET-40 ([#28](https://github.com/hevalsogut/pet-adoption-site/pull/28)) | Submit an application, start a review | Endpoints and tests | TDD red and green commits; full suite (220 tests with both merged); Hasan's review | None recorded |
| 17 Dec | PET-57 ([#29](https://github.com/hevalsogut/pet-adoption-site/pull/29)), PET-58 ([#30](https://github.com/hevalsogut/pet-adoption-site/pull/30)) | Week 2 and week 3 flow reports | Jira history and pull request times extracted with Claude Code | Every number recalculated with a script; times checked against GitHub and Jira | The script found four small errors in the week 2 numbers before the first commit |
| 17 Dec | Planning (Jira) | Check the plan against the course guide | New cards PET-56 to PET-77 with due dates | Not recorded; Heval adds it in the review of this pull request | None recorded |
| 17–18 Dec | PET-56 ([#35](https://github.com/hevalsogut/pet-adoption-site/pull/35)) | Week 3 progress report | `docs/reports/2026-12-18-week-3-progress.md` | Numbers rechecked against Jira, GitHub and git history on 18 December | Veli's review comments applied (`1d40b61`) |
| 18 Dec | PET-38 ([#37](https://github.com/hevalsogut/pet-adoption-site/pull/37)), PET-37 ([#40](https://github.com/hevalsogut/pet-adoption-site/pull/40)) | List own applications, withdraw | Endpoints and tests | Red, green and fault-injection runs saved in [`docs/tdd-evidence/`](tdd-evidence/); the green records say the implementation was written with Claude Code | None recorded |
| 18–19 Dec | PET-71 ([#41](https://github.com/hevalsogut/pet-adoption-site/pull/41)) | SRS detailed specifications | FS-01, FS-02, DT-01, SC-01 to SC-03 (SRS 1.5) | Cited tests and error codes checked against the code | Hasan's review: FS-02 locked the application before the animal, which deadlocks when finalization also closes competing applications. Changed to animal first (`ee1342b`) and implemented in PET-44. Veli's review: scenario-to-test mappings. |
| 20 Dec | PET-44 ([#46](https://github.com/hevalsogut/pet-adoption-site/pull/46)) | Close competing applications | Closure on finalization, animal-first lock order | Red `daef464`, green `93ef04b`, two fault injections, race test ([evidence](tdd-evidence/PET-44-green.txt)) | None recorded |
| 20 Dec | PET-26 ([#45](https://github.com/hevalsogut/pet-adoption-site/pull/45)) | Review of the changed requirements | Claude Code simulated an external reviewer | Review record names the revision and the evidence it checked | Not independent: Claude Code contributed to the CHG-1 materials. Stated in the [review record](reviews/2026-12-20-chg-1-review.md). |
| 19–21 Dec | Reviews of #43 and #48 | Reading the diff, running the build, drafting the review | Review comments (the review says "AI: review prepared with Claude Code") | #43: build (286 tests) and a MockMvc probe on `main` merged with the branch. #48: two injected faults, both caught (see Veli's PET-68 row). | #43: the two new 409 responses had an empty body (see Veli's PET-72 row) |

### Veli (Codex)

| Date | Card (PR) | Purpose | Adopted | How it was verified | Corrections |
| --- | --- | --- | --- | --- | --- |
| 5 Dec | PET-21 ([#11](https://github.com/hevalsogut/pet-adoption-site/pull/11)) | SRS draft | SRS v1.0 | Every baseline requirement checked for a specification and a traceability row; the four open questions checked | See PET-24 |
| 5 Dec | PET-24 ([#13](https://github.com/hevalsogut/pet-adoption-site/pull/13)) | Requirements baseline review | Codex reviewed SRS v1.0; findings B-01 to B-04 accepted; SRS v1.1 | Each finding has a decision and a reason in the [review record](reviews/2026-12-05-requirements-pre-review.md) | Not independent: Codex helped draft the SRS. Stated in the review record. |
| 17 Dec | PET-60 ([#32](https://github.com/hevalsogut/pet-adoption-site/pull/32)) | Simulated external review | Codex as the external reviewer of SRS 1.2, findings R-01 to R-05 | Follow-ups linked to cards; Veli reports that the instructor accepted the simulation | Not independent, for the same reason. Stated in the [review record](reviews/2026-12-17-simulated-external-review.md). |
| 18 Dec | PET-70 ([#36](https://github.com/hevalsogut/pet-adoption-site/pull/36)) | SRS requirement attributes and NFR checks | SRS 1.4 | `clean verify` (220 tests); 22 requirement records, references, links and counts checked | Hasan's review: FR-04, UR-03 and NFR-01 statuses were out of date after #37. Fixed in `0a27e83`. |
| 19 Dec | PET-51 (branch `PET-51-nfr-verification`, commit [`7a8b236`](https://github.com/hevalsogut/pet-adoption-site/blob/7a8b23604afd0306f484ccce5f881ed27c3b0997/docs/nfr-results.md); not merged yet) | Pre-release NFR checks against SRS 1.4 | Access and build checks, and the update of `docs/nfr-results.md` | 12 application-read tests and 7 history tests passed; clean build of 265 tests; [main CI](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50391696249) passed for the same revision | None. The release candidate measurements are still pending (PET-52). |
| 19–20 Dec | PET-72 ([#43](https://github.com/hevalsogut/pet-adoption-site/pull/43)) | Home check before approval (CHG-1) | Home check endpoint, approval rule, V7 | Red (23 failures in 29 tests), green (286 tests); [TDD record](tdd/requirement-change-1.md) | Heval's review: the two new 409 responses had an empty body instead of a problem response. Fixed with tests for the `detail` (`c21bd52`, `1a85adc`). |
| 20 Dec | PET-26 ([#45](https://github.com/hevalsogut/pet-adoption-site/pull/45)) | Evidence for the CHG-1 review | Evidence links for the review | Reviewed by Claude Code (simulated, see Heval's row) and accepted by Heval | Documentation findings applied in `8fd7c91`; finding 01 applied by Heval in `9cdab8e` (PET-44) |
| 20 Dec | PET-45 ([#47](https://github.com/hevalsogut/pet-adoption-site/pull/47)) | Reject a second finalization | Audit of the refused attempt, one-finalization constraint (V8) | Three tests failed before the implementation; 298 passed in the final clean run ([TDD record](tdd/pet-45-second-finalization.md)) | None recorded |
| 21 Dec | PET-68 ([#48](https://github.com/hevalsogut/pet-adoption-site/pull/48)) | API acceptance scenarios SC-01 and SC-02 | `ApplicationWorkflowAcceptanceTests` | `clean verify` (300 tests). Merged on 21 December (`1b8f6a7`) after approvals by Heval and Hasan. Heval's review, done with Claude Code, injected two faults on the branch: approval not putting the animal On Hold made `sc01…` fail, and a disabled duplicate check made `sc02…` fail. | None. Hasan's review (Claude Code) suggested checking the `409` details, because approval has two `409` causes since CHG-1. |
| 18–20 Dec | Reviews of [#42](https://github.com/hevalsogut/pet-adoption-site/pull/42#pullrequestreview-6418090267), [#44](https://github.com/hevalsogut/pet-adoption-site/pull/44#pullrequestreview-6426384636) and [#46](https://github.com/hevalsogut/pet-adoption-site/pull/46#pullrequestreview-6429490851) | Checking pull requests against `main`, the CI runs and their artifacts | Review comments | #42: three differences from the code and the DoD (the `/mine` row, main CI before Done, the 409 claim in D1). #44: the run history, the failed test report and the skipped coverage upload. #46: closure rules, history and lock order, with the CI reports of all 295 tests. | #42: the three differences were fixed by Hasan in `52e1f91` before the merge |
| 22 Dec | PET-54 | Draft the final report and course evidence index | [Final report](reports/final-report.md) and [evidence index](reports/evidence-index.md) | Compared report claims with main, Jira and GitHub Actions, checked local evidence links and anchors, and verified release tag status | Pending release and course evidence marked as pending. |

### Not yet confirmed

These pull requests have no AI note and no trailer, so the log cannot tell whether AI was used. Their authors confirm "no AI use" or add a row in the review of this pull request:

- Heval: #1 (PET-13), #2 (PET-28).
- Veli: #6 (PET-19), #7 (PET-20), #12 (PET-22), #16 (PET-33), #17 (PET-49), #24 (PET-48), #25 (PET-41), #26 (PET-42).

## Keeping the log up to date

From the merge of this pull request:

1. The pull request description says whether AI was used, which tool, for what, and how its output was checked. The [pull request template](../.github/pull_request_template.md) has a section for it.
2. If AI was used, the author adds a row to this log in the same pull request.
3. The reviewer checks both, as part of the review.

The same rule is in the [Kanban policies](kanban-policies.md#ai-assistance).
