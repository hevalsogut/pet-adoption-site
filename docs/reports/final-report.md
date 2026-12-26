# Final project report — Online Pet Adoption Site

Software Engineering, Topic 16 · Heval Söğüt, Veli Ünüşdü and Hasan · [PET-54](https://hevalsogut.atlassian.net/browse/PET-54)

Final, `v1.0.0` at `5d1c10f` ([source revision](https://github.com/hevalsogut/pet-adoption-site/commit/5d1c10f4a0c20ad716a4317be9bc98609eaeda67)). Updated 26 December 2026. The [GitHub release](https://github.com/hevalsogut/pet-adoption-site/releases/tag/v1.0.0) and [successful release run](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51843971457) identify the build used for assessment. The [evidence index](evidence-index.md) maps the course deliverables to their records.

## Product scope

`v1.0.0` covers the shelter workflow from publishing an available animal through recording a placement. The [SRS traceability tables](../SRS.md#requirements-traceability) define the requirements and their verification.

| MVP capability | Requirements |
| --- | --- |
| Staff maintain animal records and availability, and applicants browse available animals. | FR-01, FR-02 |
| Applicants submit or withdraw applications and view their own applications. | FR-03, FR-04 |
| Staff or Managers review applications and record decision reasons. Approval requires a passed home check and places the animal On Hold. | FR-05, FR-11 |
| A Manager finalizes one placement per animal. Finalization closes competing applications and conflicting attempts are rejected. | FR-06, FR-07 |
| Status history records changes and audit details. Staff and Managers can see actor usernames under CHG-3. | FR-08 |
| Applicant, Staff and Manager roles enforce access boundaries. | FR-09 |

In-app veterinary checks (FR-10) are outside this release. [CHG-2](../requirements-change-log.md#chg-2-impact-analysis) deferred them beyond the MVP. Course rehearsals use synthetic data in a test environment. Production deployment and use with live shelter records were outside the project scope.

## Method and delivery process

The team used Kanban to deliver small increments through Jira and GitHub. Cards carried acceptance criteria and were pulled according to capacity and dependencies. The board limits were three cards in In Progress and two in In Review. The team reviewed work in progress, throughput, cycle time and work item age. The [weekly flow reports](../metrics/reports/) provide the measurements, and the [week 3 checkpoint](2026-12-18-week-3-progress.md) records feasibility, risks and the remaining forecast.

The review bottleneck analysis led to explicit review actions. The week 3 checkpoint measured 13.9 hours from PR to first approval in week 2 and 1.1 hours in week 3. Those are checkpoint figures. The [whole-project flow summary](../metrics/reports/2026-12-22.md#part-2-the-whole-project) (PET-62) and the [second improvement assessment](../metrics/second-improvement-merge-on-approval-day.md) (PET-64) give the final figures. The [Definition of Done](../kanban-policies.md#definition-of-done) records review exceptions and requires approval on the latest commit, green PR and post-merge CI, and resolution of critical defects.

## Deviations from the plan

- **Target date.** The team aimed to finish by 24 December. At the cutoff, 58 of 65 cards were Done. On 25 December the internal target moved to 26 December. The course deadline stayed unchanged. [Final flow report](../metrics/reports/2026-12-22.md#the-24-december-goal)
- **Work-in-progress limits.** On 9 and 10 December, In Review exceeded its two-card limit twice. On 17 and 20 December, In Progress exceeded its three-card limit twice. The report also records a separate 25 December breach. [WIP history](../metrics/reports/2026-12-22.md#wip-limit-breaches-whole-project)
- **Review gate.** PRs #23 and #31 merged without prior approval. PR #10 had an earlier approval, but it was not renewed after a subsequent commit. PET-65 recorded these exceptions and formalized the last-commit approval and CI checks. [Definition of Done exceptions](../kanban-policies.md#exceptions)
- **Scope.** The team deferred FR-10 veterinary checks after the simulated client discussion. [CHG-2 decision](../requirements-change-log.md#chg-2-impact-analysis)
- **CI evidence.** No genuine CI run had failed when PET-76 was performed, so the team deliberately introduced and corrected a failing test on a feature branch to demonstrate diagnosis and recovery. [Controlled CI exercise](../ci-failure.md)

## Requirements and design

The first simulated client meeting compared the applicant's preference for a quick decision with the shelter's need for extra checks. The three candidate requirements became the basis for submitting an application for an Available animal (CR-1), recording an approval reason and placing the animal On Hold (CR-2), and allowing only one finalized placement per animal (CR-3). The [open questions log](../meetings/open-questions.md) preserves assumptions and later decisions. Client feedback and external-review simulations are labelled in their source records.

The [SRS v1.6](../SRS.md) links user and system requirements to verification and documents the submission and finalization forms, decision rules and acceptance scenarios. CHG-1 changed the already implemented approval rule. Staff or Managers must record a passed home check before approving a case. Missing or failed checks are rejected without changing state, and rejection remains a separate action. The [change log](../requirements-change-log.md) records the impact and client decisions. CHG-3 added actor usernames to status history for Staff and Managers (FR-08). CHG-2 deferred in-app veterinary checks (FR-10) beyond the MVP. [PET-73](https://hevalsogut.atlassian.net/browse/PET-73) records both decisions.

The [architecture](../architecture.md) documents the Spring Boot REST application, role checks, persistence and tooling. The [UML models](../models/README.md) cover use cases, domain classes, state transitions and sequence diagrams. The submission and finalization sequences show where a request can return HTTP 409. Finalization changes the chosen application and animal and closes competing open applications in one transaction. Database and concurrency safeguards preserve one placement per animal.

## Testing and quality

- The Maven wrapper and JDK 21 verify the build in [CI](../../.github/workflows/ci.yml). The workflow publishes test results and JaCoCo coverage. The [controlled CI failure](../ci-failure.md) documents diagnosis and correction.
- [CHG-1 regression evidence](../tdd/requirement-change-1.md) captures the failing approval tests and the green implementation. [PET-45](../tdd/pet-45-second-finalization.md) covers sequential duplicate finalization. [PET-46 evidence](../tdd-evidence/PET-46-green.txt) covers the concurrent case where one request succeeds and the other receives 409.
- [PR #48](https://github.com/hevalsogut/pet-adoption-site/pull/48) records API acceptance automation for SC-01 and SC-02. [PR #60](https://github.com/hevalsogut/pet-adoption-site/pull/60), merged on 25 December ([PET-50](https://hevalsogut.atlassian.net/browse/PET-50)), adds SC-03, the competing-applications scenario for Luna: one application is finalized and the other is closed with "animal placed", and two Managers finalizing at the same time get exactly one success. The [fault-injection record](../tdd-evidence/PET-50-fault.txt) shows that both tests fail when this behaviour is broken. C's withdrawal and a new submission after the placement are covered by separate tests, as [SC-03](../SRS.md#sc-03-competing-applications-for-luna) states.
- [PET-51 NFR verification](../nfr-results.md) passed on RC1. The access matrix passed 10 checks, p95 was 83.68 ms for browsing and 91.88 ms for submission, the Swagger participant completed all six tasks in 3 min 49 s with no assistance, and the clean build passed 309 tests. [PET-53 independent setup](../pet-53-independent-setup.md) verified README-only installation and health on Windows.
- The consolidated TDD log, controlled fault-injection report and defect log are tracked in [PET-66](https://hevalsogut.atlassian.net/browse/PET-66), [PET-67](https://hevalsogut.atlassian.net/browse/PET-67) and [PET-69](https://hevalsogut.atlassian.net/browse/PET-69). Individual existing records are linked in the index.

## Deployment and release

The [release workflow](../../.github/workflows/release.yml) verifies a tag on `main`, runs the tests, builds the Docker image, deploys it with PostgreSQL through Compose, and checks `/actuator/health`. The workflow publishes the image to GHCR after the smoke test passes. The [deployment guide](../deployment.md) documents the test environment and rollback. The existing `v0.1.0` tag provides the historical rehearsal baseline.

[PET-52](https://hevalsogut.atlassian.net/browse/PET-52) verified backup, restore and rollback with the release candidate. Restoring a compatible database backup recovered the schema and data when rolling back across migrations. The [defect log](../defects.md) records the fix for D-04 and reports no open critical defect.

| Release evidence | Result |
| --- | --- |
| Candidate deployment (PET-52) | [`v1.0.0-rc1`](https://github.com/hevalsogut/pet-adoption-site/tree/v1.0.0-rc1) at `a8c4271`. [Candidate workflow](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51783587141) passed deployment and health checks. |
| Non-functional checks (PET-51) | [NFR-01 to NFR-04 results](../nfr-results.md) passed on RC1. |
| Independent setup (PET-53) | [README-only setup record](../pet-53-independent-setup.md) confirms startup and HTTP 200 health on RC1. |
| Recovery (PET-52) | [Recovery guide and rehearsal evidence](../recovery.md#5-evidence-rehearsal-of-25-december-2026) cover backup, restore, rollback and post-rollback health checks. |
| Final release (PET-54) | [`v1.0.0` release and notes](https://github.com/hevalsogut/pet-adoption-site/releases/tag/v1.0.0) at `5d1c10f`. The [release run](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51843971457) passed 309 tests, deployment, the health smoke test and image publication. |
| Container image | `ghcr.io/hevalsogut/pet-adoption-site:1.0.0`, digest `sha256:e3764b4aebb3cb6673b2db63dc959be4e1a6c724ab0d4a1fffb97b6b872554df`. |
| Assessment archive (PET-78) | The [evidence archive record](../evidence-archive.md#archive-for-v100) links the GitHub and Jira export attached to the release. |

## Quick start for v1.0.0

1. Check out the `v1.0.0` tag in a local copy with Docker and Compose available.
2. Follow the [README quick smoke test](../../README.md#quick-smoke-test) to start the stack and check that `/actuator/health` returns UP. Use the source already checked out at `v1.0.0`.
3. Open Swagger UI, authorize with a [synthetic account](../../README.md#login-and-api-documentation), and run `GET /api/me` to verify the active role. The README also describes the published-image route.

## Limitations and follow-up

- The shelter client and the client acceptance sessions were simulated. See the [client meeting record](../meetings/2026-12-21-client-meeting.md).
- CHG-3 originated in the simulated client session. A team member reproduced the underlying history display issue during the demo. The request has no external client or instructor confirmation. Its [provenance](../requirements-change-log.md#source-of-the-change) is documented separately from the implementation and tests.
- Automatic GitHub branch protection is unavailable on the project's free private plan. The team applies the [review and CI policy](../../README.md#working-rules) manually.
- The [Swagger participant](../nfr-results.md#nfr-03-participant-result) suggested README animal-read and decision examples, clearer Swagger tags and descriptions, and additional error schemas. Those documentation improvements were deferred. All six usability tasks passed.
- The [Luna demo rehearsal on v1.0.0](../demo/2026-12-26-rehearsal-v1.0.0.txt) passed all 39 checks with Docker and PostgreSQL. [PET-55](https://hevalsogut.atlassian.net/browse/PET-55) tracks team practice and the defense.

## Lessons learned

- Treat review and dependency order as delivery controls. Earlier merges without a current approval are recorded in the policy. Checking each PR against its latest commit and its dependent cards makes that rule verifiable.
- Preserve the failing test output before implementation. Earlier commit pairs alone left ambiguity about what had run. Keeping the red result, the green result and the revision together makes later diagnosis and assessment repeatable.
- Verify business invariants at the boundary where they can fail. A sequential scenario demonstrates duplicate rejection. The concurrent scenario also exercises transaction behavior and checks the resulting state.
- Verify recovery separately from the health of an already running instance. A healthy old container can hide a failed deployment, and restoring an image does not restore a database.
- Record the provenance of feedback. Simulated reviews and client meetings were useful for testing decisions. Independent setup and measured release checks require their own evidence.
