# Week 3 integrated progress report

Online Pet Adoption Site (Topic 16). Team: Heval, Veli and Hasan. Method: Kanban.
Checkpoint: end of project week 3, 18 December 2026. Jira card: PET-56.

Written by Heval with Claude Code. The data comes from Jira, GitHub, the repository and the flow reports, and was collected on 17 December 2026 at 19:35 (Europe/Istanbul) unless a section says otherwise.

## Summary

- The core workflow works on `main`: animal records and availability, submission, review start, approval with On Hold and rejection, plus the status history behind every change. 220 automated tests pass, and CI passes on `main` (commit `9428d12`).
- 29 of 65 cards are Done. 36 remain, and the team plans to finish all of them by **24 December 2026** (see [Forecast](#remaining-scope-forecast-19-24-december)).
- The review bottleneck from week 2 has improved: time from pull request to first approval fell from 13.9 hours to 1.1 hours. The remaining wait, approval to merge, is the second process improvement (PET-64) from 19 December.
- The course guide check on 17 December found gaps in TDD evidence, requirements specification, models and CI failure evidence. Each gap now has a card with an owner and a due date ([Known gaps](#known-gaps)).

## Decision: complete the project by 24 December

On 17 December the team decided to complete the whole project, including the final report and the demonstration, by 24 December 2026. That is earlier than the course's six-week window. The reason is to keep the exam and holiday period free (risk R6) and to leave a week before the 1 January 2027 submission deadline (risk R7). Every remaining card has an owner and a due date between 18 and 24 December in Jira.

## Updated feasibility

| Area | Status | Notes |
| --- | --- | --- |
| Technology | Feasible | Java 21, Spring Boot, PostgreSQL 16, Flyway, Maven, JUnit, JaCoCo, GitHub Actions and Docker are in use and working. |
| Team capability | Feasible | All three members have merged code and documentation. |
| Data | Feasible | Synthetic accounts and records only (seed users in `V2__create_app_user_table.sql`). |
| Infrastructure | Feasible | The release workflow deploys to a local test environment with a smoke test (v0.1.0, 14 December). |
| Time | **At risk** | 36 cards in 7 days is about 4 times the throughput of weeks 2 and 3. See risk R8 and the forecast. |
| External access | **At risk** | The independent requirements review (PET-60) and the setup test (PET-53) need people outside the team. See risk R9. |

## Working increment

`main` at `9428d12`, 17 December 2026. CI run [50099019439](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50099019439) passed.

| Capability | Endpoints | Cards | Requirement |
| --- | --- | --- | --- |
| Animal records and availability | `POST`/`PUT /api/animals`, `GET /api/animals`, `GET /api/animals/{id}`, `POST /api/animals/{id}/unavailable`, `POST /api/animals/{id}/available` | PET-31 to PET-34 | FR-01, FR-02 |
| Submit an application | `POST /api/applications` | PET-36 | FR-03 |
| Start review, approve, reject | `POST /api/applications/{id}/review`, `/approve`, `/reject` | PET-40, PET-41, PET-42 | FR-05 |
| Status history | `GET /api/applications/{id}/history`, `GET /api/animals/{id}/history` | PET-47, PET-48 | FR-08 |
| Login and roles | HTTP Basic with Applicant, Staff and Manager | PET-39 | FR-09 |

Not built yet: withdrawal and the applicant's own list (FR-04: PET-37, PET-38), finalization and closing other applications (FR-06: PET-43, PET-44), and protection against a second finalization (FR-07: PET-45, PET-46).

The only released version is v0.1.0 (14 December), which was released to set up the release workflow. The working increment above is on `main` but not released yet. The release candidate is planned for 23 December (PET-52) and v1.0.0 for 24 December (PET-54).

## Requirements and design status

- **SRS:** version 1.2 (10 December), with 10 functional and 4 non-functional requirements and a traceability table. Six requirements are implemented and tested (FR-01, FR-02, FR-03, FR-05, FR-08, FR-09), but the traceability table still shows every requirement as "Planned". PET-70 (19 December) updates it, classifies user and system requirements, and makes NFR-01, NFR-03 and NFR-04 measurable.
- **FR-10** (targeted veterinary check, priority Should) has no implementation card. The team decides on 18 December, in the client meeting (PET-59), whether to implement it or defer it, and records the decision in the change log.
- **Models:** use case diagram, domain class diagram and two state diagrams (animal, application). Two sequence diagrams (PET-74) and the architecture description (PET-75) are missing.
- **Open questions:** OQ-1 to OQ-5 are still open. They are revisited in the client meetings on 18 and 21 December (PET-59, PET-63).
- **Requirement change:** see [Requirement change](#requirement-change).

## TDD and CI history

### TDD

| Card | Member | Red commit | Green commit | Time between |
| --- | --- | --- | --- | --- |
| PET-35 | Hasan | `1a53e53` (14 December 16:05) | `2cc4cf1` (16:07) | 2 minutes |
| PET-47 | Hasan | `e873372` (14 December 16:35) | `9c47740` (16:37) | 2 minutes |
| PET-36 | Heval | `1d822ba` (17 December 16:57) | `9bf5991` (16:58) | 1 minute |
| PET-40 | Heval | `4ee4175` (17 December 17:03) | `4465579` (17:04) | 1 minute |

Every red commit came 1 or 2 minutes before its green commit, so the commits do not show that the failing test was run before the implementation was written. For PET-36 and PET-40, the red step failed at compile time (the service class did not exist yet), which the course guide treats as weak evidence. No failing test output was saved for any cycle. Veli has no separate red commit yet.

Actions: the TDD evidence log (PET-66, 22 December) documents at least five cycles with saved output, at least one per member, preferring cycles where an assertion fails. From 17 December, the red test is committed and run, and its output saved, before the implementation is written (week 3 action, owner Hasan).

### Continuous integration

- 62 CI runs since 3 December: 55 passed, 7 were cancelled, none failed. 2 release workflow runs passed.
- The pipeline has never failed, so there is no failure diagnosis yet. PET-76 (20 December) runs a labelled, controlled failure exercise on a feature branch.
- Coverage on `main` at `564a826` (before PET-36 and PET-40): core logic (animal, application and history packages) 98.8% of lines and 93.6% of branches, above the proposed 80% and 70% targets. Details: [week 3 flow report](../metrics/reports/2026-12-14.md#test-coverage-snapshot).

### Review and merge

From pull requests #20 to #26: 6 of 7 were approved before merge. PR #23 (PET-18) was merged without review; PET-65 (19 December) documents the exception and adds a late review. PET-41 and PET-42 were merged before PET-36 and PET-40, which they depend on. The conflicts were resolved, and PET-36 and then PET-40 were merged on 17 December.

## Initial NFR check results

**To be added from PET-51 (Veli, 18 December).** The initial checks are NFR-01 (another applicant cannot read an application's history) and NFR-04 (a clean checkout builds and tests with the Maven wrapper, and CI runs the same command). The full checks, including NFR-02 latency and NFR-03 usability, run on the release candidate on 23 December.

## Requirement change

**To be added from PET-25 and PET-59 (Hasan, 18 December).** The proposed change is the course's Topic 16 challenge: an additional staff review criterion or approval step before placement. It changes the approval rule from PET-41, which is already implemented. The change request, impact analysis and client decision will be recorded in `docs/requirements-change-log.md`, which PET-25 creates. The implementation with revised tests is PET-72 (Veli, 20 December). A second change (PET-73, 22 December) comes from the client meeting on 21 December or the independent review.

## Risk register review

Reviewed by Heval on 17 December. The [risk register](../risks.md) is updated.

| Risk | Change | Reason |
| --- | --- | --- |
| R1 Scope too large | Likelihood Medium → High | 36 cards remain for 7 days |
| R2 CI or Docker delays | Closed | CI since 3 December; Docker and the release workflow since 14 December |
| R3 Two placements | Mitigation linked to PET-45 and PET-46 | Finalization is not built yet |
| R4 Client unavailable | Likelihood Low → Medium | One client meeting so far, and the PET-24 review was AI-assisted |
| R5 Board not real time | Likelihood Medium → High | Happened in weeks 2 and 3; a new action started on 17 December |
| R7 Late start | Likelihood High → Medium | The 24 December plan leaves a week before the deadline |
| R8 (new) Compressed plan | High / High | See [Forecast](#remaining-scope-forecast-19-24-december) |
| R9 (new) Outside reviewers | Medium / High | PET-60 and PET-53 depend on people outside the team |
| R10 (new) AI-assisted work | Medium / High | Recording and explaining AI-assisted work (PET-77) |

The risk reviews for weeks 1 and 2 were not done. This was found during this review and is recorded in the register.

## Remaining scope forecast (19–24 December)

36 cards are not Done: 29 in Backlog, 4 in Ready, 1 in In Progress and 2 in In Review. By member: Hasan 13, Heval 12, Veli 11.

| Due date | Cards | Planned |
| --- | --- | --- |
| 18 December | 5 | PET-25, PET-56, PET-57, PET-58, PET-59 |
| 19 December | 4 | PET-38, PET-43, PET-65, PET-70 |
| 20 December | 6 | PET-26, PET-37, PET-71, PET-72, PET-75, PET-76 |
| 21 December | 6 | PET-44, PET-45, PET-61, PET-63, PET-68, PET-77 |
| 22 December | 6 | PET-46, PET-60, PET-66, PET-67, PET-73, PET-74 |
| 23 December | 6 | PET-50, PET-51, PET-52, PET-53, PET-64, PET-69 |
| 24 December | 3 | PET-54, PET-55, PET-62 |

Throughput so far: week 1 (30 November to 3 December) 5 cards, week 2 (7 to 13 December) 8, week 3 (14 to 17 December) 9, including PET-36 and PET-40 on 17 December at 19:19. The plan needs about 5 cards a day, which is about 4 times the recent rate. It is still realistic because 25 of the 36 cards are documentation, process, review or operations tasks of a few hours each. The other 11 write code or tests (PET-37, 38, 43, 44, 45, 46, 50, 67, 68, 72 and 76), and the risk is in those on the critical path:

- PET-43 (finalization, 19 December) blocks PET-44, PET-45, PET-46 and the acceptance test PET-50.
- PET-25 and the 18 December client meeting block the change implementation PET-72.
- All feature cards must be merged before the release candidate on 23 December (PET-52), which PET-51 and PET-53 use.

How the plan is kept: every evening, the cards due that day are compared with Done in Jira. A late card is pulled forward the next morning, before any new card, and its dependent cards move with it. Reviews come before new work, and pull requests are merged on the day of approval.

## Known gaps

| Gap found in the course guide check (17 December) | Card | Owner | Due |
| --- | --- | --- | --- |
| No week 2 and week 3 flow metrics | PET-57, PET-58 (in review) | Heval | 18 December |
| No approved requirement change and no change log | PET-25, PET-59, PET-72, PET-73 | Hasan, Veli | 18 to 22 December |
| Only one client meeting | PET-59, PET-63 | Hasan | 18, 21 December |
| Independent requirements review was AI-assisted | PET-60 | Veli | 22 December |
| SRS lacks user/system classification, full attributes, measurable NFRs, form-based specifications, decision table and scenarios | PET-70, PET-71 | Veli, Heval | 19, 20 December |
| No sequence diagrams or architecture description | PET-74, PET-75 | Veli, Hasan | 22, 20 December |
| No Definition of Done; PR #23 merged without review | PET-65 | Hasan | 19 December |
| No documented TDD cycles with saved failure output | PET-66 | Heval | 22 December |
| Fault-injection check not recorded | PET-67 | Hasan | 22 December |
| Only one acceptance scenario planned | PET-68, PET-50 | Veli, Hasan | 21, 23 December |
| No defect log | PET-69 | Heval | 23 December |
| No failed CI run | PET-76 | Hasan | 20 December |
| No AI assistance log | PET-77 | Hasan | 21 December |
| Only one process improvement with evidence | PET-64 | Heval | 23 December |
| No rollback demonstration | PET-52 | Hasan | 23 December |
| FR-10 has no card | Decision in PET-59 | Hasan | 18 December |

## AI assistance this week

| Member | Tool | Used for | Evidence |
| --- | --- | --- | --- |
| Hasan | Claude Code | PET-35, PET-47, PET-17 and PET-18 (code, tests, Docker and the release workflow) | Commits on 14 December with the `Co-Authored-By: Claude` trailer |
| Heval | Claude Code | PET-36 and PET-40 (code and tests), the course guide check, the new cards PET-56 to PET-77 and the plan, the merges of PET-36 and PET-40, the week 2 and week 3 flow reports and this report | Commits on 17 December with the trailer; AI notes in pull requests #27 to #30 |
| Veli | None recorded | PET-41, PET-42 and PET-48 commits have no AI trailer | |

Each member checked the AI output by running the full test suite or by recalculating the numbers. The complete log, including earlier weeks (for example the Codex-assisted SRS draft and PET-24 review), is PET-77.

## Sources

- Flow reports: [week 1](../metrics/reports/2026-11-30.md), [week 2](../metrics/reports/2026-12-07.md), [week 3](../metrics/reports/2026-12-14.md), [bottleneck analysis](../metrics/bottleneck-analysis-in-review.md)
- [SRS](../SRS.md), [models](../models/README.md), [risk register](../risks.md), [open questions](../meetings/open-questions.md)
- Jira project PET (cards PET-13 to PET-77); GitHub pull requests #1 to #30
