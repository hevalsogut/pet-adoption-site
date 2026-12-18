# Week 3 integrated progress report

Online Pet Adoption Site (Topic 16). Team: Heval, Veli and Hasan. Method: Kanban.
Checkpoint: end of project week 3, 18 December 2026. Jira card: PET-56.

Written by Heval with Claude Code. The data comes from Jira, GitHub, the repository and the flow reports, and was collected on 18 December 2026 at 00:30 (Europe/Istanbul) unless a section says otherwise.

## Summary

- The core workflow works on `main`: animal records and availability, submission, review start, approval with On Hold and rejection, plus the status history behind every change. 220 automated tests pass, and CI passes on `main` (commit `eea6748`).
- 34 of 65 cards are Done. 31 remain, and the team plans to finish all of them by **24 December 2026** (see [Forecast](#remaining-scope-forecast-19-24-december)). Week 3 delivered 14 cards.
- The first approved requirement change, **CHG-1 (home check before approval)**, is specified, analysed and accepted. It changes the approval rule that is already implemented. The code change is PET-72 (20 December). See [Requirement change](#requirement-change).
- The first NFR checks passed: access control on the history endpoint (NFR-01) and the repeatable build (NFR-04). Response time and usability are checked on the release candidate. See [Initial NFR check results](#initial-nfr-check-results).
- The review bottleneck from week 2 has improved: time from pull request to first approval fell from 13.9 hours to 1.1 hours. But PR #31 was merged without an approval, on the day the team agreed not to do that (see [Review and merge](#review-and-merge)).
- The course guide check on 17 December found gaps in TDD evidence, requirements specification, models and CI failure evidence. Each gap has a card with an owner and a due date ([Known gaps](#known-gaps)).

## Decision: complete the project by 24 December

On 17 December the team decided to complete the whole project, including the final report and the demonstration, by 24 December 2026. That is earlier than the course's six-week window. The reason is to keep the exam and holiday period free (risk R6) and to leave a week before the 1 January 2027 submission deadline (risk R7). Every remaining card has an owner and a due date between 18 and 24 December in Jira.

## Updated feasibility

| Area | Status | Notes |
| --- | --- | --- |
| Technology | Feasible | Java 21, Spring Boot, PostgreSQL 16, Flyway, Maven, JUnit, JaCoCo, GitHub Actions and Docker are in use and working. |
| Team capability | Feasible | All three members have merged code and documentation. |
| Data | Feasible | Synthetic accounts and records only (seed users in `V2__create_app_user_table.sql`). |
| Infrastructure | Feasible | The release workflow deploys to a local test environment with a smoke test (v0.1.0, 14 December). |
| Time | **At risk** | 30 cards in the 6 days from 19 to 24 December is 5 a day, 1.4 times the week 3 rate (14 cards in 4 days). See risk R8 and the forecast. |
| External access | **At risk** | The independent requirements review (PET-60) was done as a simulation, which Veli reports the instructor accepted. The setup test (PET-53) and the feedback for the second change (PET-73) still need people outside the team. See risk R9. |

## Working increment

`main` at `eea6748`, 17 December 2026. CI run [50145404382](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50145404382) passed. The application code has not changed since `9428d12` (PET-36 and PET-40); the later merges are documents only.

| Capability | Endpoints | Cards | Requirement |
| --- | --- | --- | --- |
| Animal records and availability | `POST`/`PUT /api/animals`, `GET /api/animals`, `GET /api/animals/{id}`, `POST /api/animals/{id}/unavailable`, `POST /api/animals/{id}/available` | PET-31 to PET-34 | FR-01, FR-02 |
| Submit an application | `POST /api/applications` | PET-36 | FR-03 |
| Start review, approve, reject | `POST /api/applications/{id}/review`, `/approve`, `/reject` | PET-40, PET-41, PET-42 | FR-05 (before CHG-1) |
| Status history | `GET /api/applications/{id}/history`, `GET /api/animals/{id}/history` | PET-47, PET-48 | FR-08 |
| Login and roles | HTTP Basic with Applicant, Staff and Manager | PET-39 | FR-09 |

Not built yet: withdrawal and the applicant's own list (FR-04: PET-37, PET-38), finalization and closing other applications (FR-06: PET-43, PET-44), protection against a second finalization (FR-07: PET-45, PET-46), and the home check from CHG-1 (FR-05 changed, FR-11: PET-72).

The only released version is v0.1.0 (14 December), which was released to set up the release workflow. The working increment above is on `main` but not released yet. The release candidate is planned for 23 December (PET-52) and v1.0.0 for 24 December (PET-54).

## Requirements and design status

- **SRS:** version 1.3 (17 December), with 11 functional and 4 non-functional requirements and a traceability table. Version 1.3 adds CHG-1 (FR-05 changed, FR-11 new). Six requirements are implemented and tested (FR-01, FR-02, FR-03, FR-05 before CHG-1, FR-08, FR-09), but the traceability table still shows every requirement as "Planned". PET-70 (19 December) updates it, classifies user and system requirements, and makes NFR-01, NFR-03 and NFR-04 measurable.
- **Independent requirements review (PET-60, 17 December):** a simulated external review of SRS 1.2, done with Codex as the reviewer at Veli's request, and compared again with SRS 1.3. Codex had helped prepare the SRS, so the review is not fully independent. Veli reports that the instructor accepted the simulation. It found five issues: R-01 "open applications" is not defined in FR-06; R-02 the losing request in a finalization race; R-03 the veterinary check in FR-10; R-04 NFR-03 has no success criteria; R-05 the traceability table still says "Planned". Their follow-ups are in PET-45, PET-46, PET-50, PET-51, PET-54, PET-63 and PET-70. [Review record](../reviews/2026-12-17-simulated-external-review.md).
- **FR-10** (targeted veterinary check, priority Should) has no implementation card. It was not decided in the 17 December meeting. The review recommends deferring new behaviour until the client answers OQ-2 (finding R-03), so the decision moves to the client meeting on 21 December (PET-63) and is recorded in the change log.
- **Models:** use case diagram, domain class diagram and two state diagrams (animal, application), updated for CHG-1. Two sequence diagrams (PET-74) and the architecture description (PET-75) are missing.
- **Open questions:** OQ-1 to OQ-7 are open. OQ-6 (can applicants see the home check) and OQ-7 (does a home check expire) were added on 17 December. All are revisited in the client meeting on 21 December (PET-63).

## TDD and CI history

### TDD

| Card | Member | Red commit | Green commit | Time between |
| --- | --- | --- | --- | --- |
| PET-35 | Hasan | `1a53e53` (14 December 16:05) | `2cc4cf1` (16:07) | 2 minutes |
| PET-47 | Hasan | `e873372` (14 December 16:35) | `9c47740` (16:37) | 2 minutes |
| PET-36 | Heval | `1d822ba` (17 December 16:57) | `9bf5991` (16:58) | 1 minute |
| PET-40 | Heval | `4ee4175` (17 December 17:03) | `4465579` (17:04) | 1 minute |

Every red commit came 1 or 2 minutes before its green commit, so the commits do not show that the failing test was run before the implementation was written. For PET-36 and PET-40, the red step failed at compile time (the service class did not exist yet), which the course guide treats as weak evidence. No failing test output was saved for any cycle. Veli has no separate red commit yet.

Actions: the TDD evidence log (PET-66, 22 December) documents at least five cycles with saved output, at least one per member, preferring cycles where an assertion fails. From 17 December, the red test is committed and run, and its output saved, before the implementation is written (week 3 action, owner Hasan). PET-72 (CHG-1) is a good candidate: its new regression tests fail on an assertion against today's approval rule, not at compile time.

### Continuous integration

- 73 CI runs since 3 December: 65 passed, 8 were cancelled, none failed. 2 release workflow runs passed.
- The pipeline has never failed, so there is no failure diagnosis yet. PET-76 (20 December) runs a labelled, controlled failure exercise on a feature branch.
- Coverage of the current code (`eea6748`, re-run on 18 December with `./mvnw -B verify`, 220 tests passed): core logic (animal, application and history packages) 99.0% of lines (287 of 290) and 93.9% of branches (77 of 82), above the proposed 80% and 70% targets. At `564a826`, before PET-36 and PET-40, it was 98.8% and 93.6% ([week 3 flow report](../metrics/reports/2026-12-14.md#test-coverage-snapshot)).

### Review and merge

From pull requests #20 to #34, 13 of 15 had an approval before they were merged. The two exceptions:

- PR #23 (PET-18, 14 December) was merged without review. PET-65 (19 December) documents the exception and adds a late review.
- PR #31 (PET-25, 17 December) was merged at 22:38, four minutes after Veli requested changes, and without an approval. The requested changes were made in PR #33, which Veli approved before it was merged. This broke the week 3 action "no merge without approval" (owner Veli), agreed the same day.

GitHub branch protection is not available on our free private repository (see the README working rules), so the rule cannot be enforced by GitHub. Proposed, for the team to decide: from 18 December only the approving reviewer merges a pull request, never its author, and PET-65 records the PR #31 exception and this rule in the Definition of Done. The other options, making the repository public or moving to a paid GitHub plan, would allow branch protection.

PET-41 and PET-42 were merged before PET-36 and PET-40, which they depend on. The conflicts were resolved, and PET-36 and then PET-40 were merged on 17 December. The week 3 action "merge in dependency order" (owner Heval) addresses this.

## Initial NFR check results

Veli ran the first two checks on 17 December against `main` at `9428d12` (Windows, Microsoft OpenJDK 21.0.9, Maven wrapper, in-memory H2 test profile with synthetic accounts). Source: [`docs/nfr-results.md`](https://github.com/hevalsogut/pet-adoption-site/blob/bcfba2caf5daaa702690d22af663f03f9037bf02/docs/nfr-results.md) on the PET-51 branch. PET-51 stays In Progress until the release candidate checks on 23 December, and the file is merged with it.

| Requirement | Check | Result |
| --- | --- | --- |
| NFR-01 Access control | Run `StatusHistoryEndpointTests` in the Maven build. The owner reads their own application history; another authenticated Applicant gets HTTP 404. | **Passed** for the application history endpoint: 7 of 7 tests. The application and status routes are checked on the release candidate. |
| NFR-04 Repeatable build | `mvnw -B -ntp clean verify` from a clean worktree, and check that CI uses JDK 21 and the wrapper's `verify` goal. | **Passed**: 220 tests, 0 failures, 0 errors, 0 skipped. [CI passed on the same revision](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50099019439). |
| NFR-02 Response time | Seed 100 animals and 100 applications, warm up, then 30 measured requests per operation. Record errors and p95 for browsing and submission. | Not run yet. Release candidate, 23 December. |
| NFR-03 Usability | A reviewer follows the README and completes the workflow in Swagger UI as Applicant, Staff and Manager, including finalization. | Not run yet. Release candidate, 23 December. The success criteria come from PET-70 (review finding R-04). |

What this shows so far: both passed checks reuse automated tests and the CI build, so they can be repeated cheaply on the release candidate. NFR-01 is only proven for one route. NFR-02 and NFR-03 have no evidence yet, and NFR-03 needs finalization (PET-43) and the home check (PET-72) to be built first.

## Requirement change

**CHG-1: home check before approval.** Recorded by Hasan in the [requirements change log](../requirements-change-log.md) (PET-25) and presented in the client meeting on 17 December (PET-59).

- **Source:** the course instructor's change challenge for Topic 16: "an additional staff review criterion or approval step before placement". An instructor-issued change counts as approved.
- **Change:** Staff or a Manager records a home check result (`PASSED` or `FAILED`, with a required note) for an application that is In Review (FR-11, new). Approval needs a recorded `PASSED` result; otherwise it returns 409 and nothing changes (FR-05, changed). Rejection needs no home check, and a `FAILED` result does not reject the application by itself.
- **Why it matters for the course:** it changes the approval rule that is already implemented and merged (PET-41), so it is also the "change to an existing implemented rule".
- **Impact (medium):** one new endpoint (suggested `PUT /api/applications/{id}/home-check`), four new fields on the application, one Flyway migration (V7 or the next free number), a check in `ApplicationDecisionService.approve`, a `SecurityConfig` rule, and updated approval tests plus new regression tests. The test setup of later cards that approve applications (PET-43 to PET-46, PET-50) and the scenarios and demo (PET-55, PET-63, PET-68, PET-74) must record a passed home check first. PET-41 is not reopened.
- **Decision:** accepted as written in a **simulated** client meeting (a role-play, recorded as such in the [meeting notes](../meetings/2026-12-17-week-3-client-meeting.md)). D1: CHG-1 accepted. D2: a failed home check does not reject automatically. D3: the home check is shown in the 21 December demo. D4: applicant visibility and expiry stay open (OQ-6, OQ-7).
- **Status:** SRS 1.3 and the use case, class and state models are updated. The code and regression tests are PET-72 (Veli, 20 December), not started.

A second change (PET-73, Hasan, 22 December) comes from the client meeting on 21 December or from outside feedback.

## Risk register review

Reviewed by Heval on 17 December, and updated at 00:30 on 18 December after the evening merges. The [risk register](../risks.md) is updated.

| Risk | Change | Reason |
| --- | --- | --- |
| R1 Scope too large | Likelihood Medium → High | 31 cards remain for 7 days |
| R2 CI or Docker delays | Closed | CI since 3 December; Docker and the release workflow since 14 December |
| R3 Two placements | Mitigation linked to PET-45 and PET-46 | Finalization is not built yet |
| R4 Client unavailable | Likelihood Low → Medium | Both client meetings and the requirements review were simulated |
| R5 Board not real time | Likelihood Medium → High | Happened in weeks 2 and 3; a new action started on 17 December |
| R7 Late start | Likelihood High → Medium | The 24 December plan leaves a week before the deadline. The lower likelihood holds only while that plan holds (R8, High/High) |
| R8 (new) Compressed plan | High / High | See [Forecast](#remaining-scope-forecast-19-24-december) |
| R9 (new) Outside reviewers | Medium / High | PET-53 and PET-73 depend on people outside the team; PET-60 was done as a simulation |
| R10 (new) AI-assisted work | Medium / High | Recording and explaining AI-assisted work (PET-77) |

The risk reviews for weeks 1 and 2 were not done. This was found during this review and is recorded in the register.

## Remaining scope forecast (19–24 December)

31 cards are not Done: 29 in Backlog and 2 In Progress (PET-51, PET-56). By member: Hasan 11, Heval 10, Veli 10.

| Due date | Cards | Planned |
| --- | --- | --- |
| 18 December | 1 | PET-56 |
| 19 December | 4 | PET-38, PET-43, PET-65, PET-70 |
| 20 December | 6 | PET-26, PET-37, PET-71, PET-72, PET-75, PET-76 |
| 21 December | 6 | PET-44, PET-45, PET-61, PET-63, PET-68, PET-77 |
| 22 December | 5 | PET-46, PET-66, PET-67, PET-73, PET-74 |
| 23 December | 6 | PET-50, PET-51, PET-52, PET-53, PET-64, PET-69 |
| 24 December | 3 | PET-54, PET-55, PET-62 |

Throughput so far: week 1 (30 November to 3 December) 5 cards, week 2 (7 to 13 December) 8, week 3 (14 to 17 December) 14, ten of them on 17 December alone. From 19 to 24 December the plan needs 30 cards, 5 a day. That is 1.4 times the week 3 rate (3.5 a day) and about 4 times the week 2 rate. It is still realistic because 20 of the 31 cards are documentation, process, review or operations tasks of a few hours each. The other 11 write code or tests (PET-37, 38, 43, 44, 45, 46, 50, 67, 68, 72 and 76), and the risk is in those on the critical path:

- PET-43 (finalization, 19 December) blocks PET-44, PET-45, PET-46 and the acceptance test PET-50.
- PET-72 (CHG-1 code, 20 December) changes approval, which the tests of PET-43 to PET-46 and PET-50 use in their setup. Whichever of PET-43 and PET-72 merges second must update the other's approval setup, so the two owners agree the order before they start.
- All feature cards must be merged before the release candidate on 23 December (PET-52), which PET-51 and PET-53 use.

How the plan is kept: every evening, the cards due that day are compared with Done in Jira. A late card is pulled forward the next morning, before any new card, and its dependent cards move with it. Reviews come before new work, and pull requests are merged on the day of approval.

## Known gaps

| Gap found in the course guide check (17 December) | Card | Owner | Due | Status on 18 December |
| --- | --- | --- | --- | --- |
| No week 2 and week 3 flow metrics | PET-57, PET-58 | Heval | 18 December | Done |
| No approved requirement change and no change log | PET-25, PET-59, PET-72, PET-73 | Hasan, Veli | 18 to 22 December | CHG-1 recorded and accepted; code (PET-72) and second change (PET-73) open |
| Only one client meeting | PET-59, PET-63 | Hasan | 18, 21 December | Second meeting held (simulated); third on 21 December |
| Independent requirements review was AI-assisted | PET-60 | Veli | 22 December | Done as a simulated review; Veli reports the instructor accepted it |
| SRS lacks user/system classification, full attributes, measurable NFRs, form-based specifications, decision table and scenarios | PET-70, PET-71 | Veli, Heval | 19, 20 December | Open |
| No sequence diagrams or architecture description | PET-74, PET-75 | Veli, Hasan | 22, 20 December | Open |
| No Definition of Done; PR #23 merged without review (and PR #31 on 17 December) | PET-65 | Hasan | 19 December | Open |
| No documented TDD cycles with saved failure output | PET-66 | Heval | 22 December | Open |
| Fault-injection check not recorded | PET-67 | Hasan | 22 December | Open |
| Only one acceptance scenario planned | PET-68, PET-50 | Veli, Hasan | 21, 23 December | Open |
| No defect log | PET-69 | Heval | 23 December | Open |
| No failed CI run | PET-76 | Hasan | 20 December | Open |
| No AI assistance log | PET-77 | Hasan | 21 December | Open |
| Only one process improvement with evidence | PET-64 | Heval | 23 December | Open |
| No rollback demonstration | PET-52 | Hasan | 23 December | Open |
| FR-10 has no card | PET-63 | Hasan | 21 December | Not decided on 17 December; moved to the 21 December meeting |

## AI assistance this week

| Member | Tool | Used for | Evidence |
| --- | --- | --- | --- |
| Hasan | Claude Code | PET-35, PET-47, PET-17 and PET-18 (code, tests, Docker and the release workflow); PET-25 and PET-59 (change log, SRS 1.3, models, meeting notes) | Commits on 14 and 17 December with the `Co-Authored-By: Claude` trailer |
| Heval | Claude Code | PET-36 and PET-40 (code and tests; Veli opened PRs #27 and #28 on GitHub, but all their commits are Heval's), the course guide check, the new cards PET-56 to PET-77 and the plan, the merges of PET-36 and PET-40, the week 2 and week 3 flow reports and this report | Commits on 17 December with the trailer; AI notes in pull requests #27 to #30 |
| Veli | Codex | PET-60 (Codex played the external reviewer) | Stated in the [review record](../reviews/2026-12-17-simulated-external-review.md); the PET-41, PET-42, PET-48 and PET-60 commits have no AI trailer |

Each member checked the AI output by running the full test suite or by recalculating the numbers. The complete log, including earlier weeks (for example the Codex-assisted SRS draft and PET-24 review), is PET-77.

## Sources

- Flow reports: [week 1](../metrics/reports/2026-11-30.md), [week 2](../metrics/reports/2026-12-07.md), [week 3](../metrics/reports/2026-12-14.md), [bottleneck analysis](../metrics/bottleneck-analysis-in-review.md)
- [SRS](../SRS.md), [requirements change log](../requirements-change-log.md), [models](../models/README.md), [risk register](../risks.md), [open questions](../meetings/open-questions.md), [week 3 client meeting](../meetings/2026-12-17-week-3-client-meeting.md), [simulated requirements review](../reviews/2026-12-17-simulated-external-review.md)
- NFR results: `docs/nfr-results.md` on the PET-51 branch (commit `bcfba2c`)
- Jira project PET (cards PET-13 to PET-77); GitHub pull requests #1 to #34
