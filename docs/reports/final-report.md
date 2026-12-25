# Final project report — Online Pet Adoption Site

Software Engineering, Topic 16 · Heval Söğüt, Veli Ünüşdü and Hasan · [PET-54](https://hevalsogut.atlassian.net/browse/PET-54)

Draft evidence snapshot, 22 December 2026. The implementation baseline is `main` at `6758f1d`, with [passing CI](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51014140165). The final version is awaiting release verification. The [evidence index](evidence-index.md) maps course deliverables to their records and highlights the outstanding evidence.

## Method and delivery process

The team used Kanban to deliver small increments through Jira and GitHub. Cards carried acceptance criteria and were pulled according to capacity and dependencies. The board limits were three cards in In Progress and two in In Review. The team reviewed work in progress, throughput, cycle time and work item age. The [weekly flow reports](../metrics/reports/) provide the measurements, and the [week 3 checkpoint](2026-12-18-week-3-progress.md) records feasibility, risks and the remaining forecast.

The review bottleneck analysis led to explicit review actions. The week 3 checkpoint measured 13.9 hours from PR to first approval in week 2 and 1.1 hours in week 3. Those are checkpoint figures. The [whole-project flow summary](../metrics/reports/2026-12-22.md#part-2-the-whole-project) (PET-62) and the [second improvement assessment](../metrics/second-improvement-merge-on-approval-day.md) (PET-64) give the final figures. The [Definition of Done](../kanban-policies.md#definition-of-done) records review exceptions and requires approval on the latest commit, green PR and post-merge CI, and resolution of critical defects.

## Requirements and design

The first simulated client meeting compared the applicant's preference for a quick decision with the shelter's need for extra checks. The three candidate requirements became the basis for submitting an application for an Available animal (CR-1), recording an approval reason and placing the animal On Hold (CR-2), and allowing only one finalized placement per animal (CR-3). The [open questions log](../meetings/open-questions.md) preserves assumptions and later decisions. Client feedback and external-review simulations are labelled in their source records.

The [SRS v1.5](../SRS.md) links user and system requirements to verification and documents the submission and finalization forms, decision rules and acceptance scenarios. CHG-1 changed the already implemented approval rule. Staff or Managers must record a passed home check before approving a case. Missing or failed checks are rejected without changing state, and rejection remains a separate action. The [change log](../requirements-change-log.md) records the impact and client decisions. CHG-2 and CHG-3 are recorded from the 21 December role-play, with the second baseline change still tracked in [PET-73](https://hevalsogut.atlassian.net/browse/PET-73).

The [architecture](../architecture.md) documents the Spring Boot REST application, role checks, persistence and tooling. The [UML models](../models/README.md) cover use cases, domain classes, state transitions and sequence diagrams. The submission and finalization sequences show where a request can return HTTP 409. Finalization changes the chosen application and animal and closes competing open applications in one transaction. Database and concurrency safeguards preserve one placement per animal.

## Testing and quality

- The Maven wrapper and JDK 21 verify the build in [CI](../../.github/workflows/ci.yml). The workflow publishes test results and JaCoCo coverage. The [controlled CI failure](../ci-failure.md) documents diagnosis and correction.
- [CHG-1 regression evidence](../tdd/requirement-change-1.md) captures the failing approval tests and the green implementation. [PET-45](../tdd/pet-45-second-finalization.md) covers sequential duplicate finalization. [PET-46 evidence](../tdd-evidence/PET-46-green.txt) covers the concurrent case where one request succeeds and the other receives 409.
- [PR #48](https://github.com/hevalsogut/pet-adoption-site/pull/48) records API acceptance automation for SC-01 and SC-02. [PR #60](https://github.com/hevalsogut/pet-adoption-site/pull/60), merged on 25 December ([PET-50](https://hevalsogut.atlassian.net/browse/PET-50)), adds SC-03, the competing-applications scenario for Luna: one application is finalized and the other is closed with "animal placed", and two Managers finalizing at the same time get exactly one success. The [fault-injection record](../tdd-evidence/PET-50-fault.txt) shows that both tests fail when this behaviour is broken. C's withdrawal and a new submission after the placement are covered by separate tests, as [SC-03](../SRS.md#sc-03-competing-applications-for-luna) states.
- Initial access-control and reproducible-build checks are recorded in [PET-51](https://hevalsogut.atlassian.net/browse/PET-51). Full-version evidence still needs the release candidate, including p95 latency and the Swagger UI usability run. README-only installation by a person outside the team is tracked separately in [PET-53](https://hevalsogut.atlassian.net/browse/PET-53).
- The consolidated TDD log, controlled fault-injection report and defect log are tracked in [PET-66](https://hevalsogut.atlassian.net/browse/PET-66), [PET-67](https://hevalsogut.atlassian.net/browse/PET-67) and [PET-69](https://hevalsogut.atlassian.net/browse/PET-69). Individual existing records are linked in the index.

## Deployment and release

The [release workflow](../../.github/workflows/release.yml) verifies a tag on `main`, runs the tests, builds the Docker image, deploys it with PostgreSQL through Compose, and checks `/actuator/health`. The workflow publishes the image to GHCR after the smoke test passes. The [deployment guide](../deployment.md) documents the test environment and rollback. The existing `v0.1.0` tag provides the historical rehearsal baseline.

[PET-52](https://hevalsogut.atlassian.net/browse/PET-52) tracks the candidate deployment, backup/restore and rollback rehearsal. An older application image leaves newer Flyway migrations in place, so the rehearsal needs to show how data can be recovered when rollback crosses an incompatible migration. The known deployment defect and its impact on smoke-test results are recorded in the [Definition of Done](../kanban-policies.md#exceptions).

| Release evidence | Status at this snapshot |
| --- | --- |
| `v1.0.0-rc1` tag, tested revision, run and smoke-test evidence | Pending [PET-52](https://hevalsogut.atlassian.net/browse/PET-52) |
| NFR report, independent setup record, recovery and defect evidence | Pending [PET-51](https://hevalsogut.atlassian.net/browse/PET-51), [PET-53](https://hevalsogut.atlassian.net/browse/PET-53), [PET-52](https://hevalsogut.atlassian.net/browse/PET-52) and [PET-69](https://hevalsogut.atlassian.net/browse/PET-69) |
| Final `v1.0.0` tag and successful deployment/publish run | Pending release readiness |
| Final image URI/digest and published release notes | Pending the successful final release run |

The final release notes should identify the tested revision, covered cards and requirement IDs, known defects or deferred scope, and the deployment run and image digest. The final links belong in this report and the index when they exist.

## Lessons learned

- Treat review and dependency order as delivery controls. Earlier merges without a current approval are recorded in the policy. Checking each PR against its latest commit and its dependent cards makes that rule verifiable.
- Preserve the failing test output before implementation. Earlier commit pairs alone left ambiguity about what had run. Keeping the red result, the green result and the revision together makes later diagnosis and assessment repeatable.
- Verify business invariants at the boundary where they can fail. A sequential scenario demonstrates duplicate rejection. The concurrent scenario also exercises transaction behavior and checks the resulting state.
- Verify recovery separately from the health of an already running instance. A healthy old container can hide a failed deployment, and restoring an image does not restore a database.
- Record the provenance of feedback. Simulated reviews and client meetings were useful for testing decisions. Independent setup and measured release checks require their own evidence.
