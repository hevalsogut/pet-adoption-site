# Defect log

PET-69. The course guide (section 9) asks for a defect log and an analysis of at least three significant defects or controlled diagnostic exercises.

This log has **four real defects** (D-01 to D-04) and **two controlled exercises** (X-01, X-02). A controlled exercise is a fault put in on purpose to check that a test or the pipeline notices it. It is labelled as such and is not counted as a real defect.

Collected on 24 December 2026 from the git history, the pull request reviews and the saved test output. Times are Europe/Istanbul.

## Summary

| ID | Kind | Jira | Found | Class | Severity | Status | Lesson led to |
| --- | --- | --- | --- | --- | --- | --- | --- |
| [D-01](#d-01-a-test-read-the-database-before-hibernate-wrote-to-it) | Real (test code) | PET-40 | 17 Dec, while making PET-40 green | Integration | Low | Fixed | A test change: every later JDBC read in a transactional test flushes first |
| [D-02](#d-02-home-check-conflicts-returned-409-with-an-empty-body) | Real (product) | PET-72 | 19 Dec, code review of #43 | Integration | Medium | Fixed | A test change: the 409 tests now check the problem `detail` |
| [D-03](#d-03-two-v2-migrations) | Real (product) | PET-31 | 9 Dec, after #10 merged | Configuration | High | Fixed before `main` | A policy change: merge on the day of approval (PET-64) |
| [D-04](#d-04-a-failed-deployment-can-be-reported-as-deployed) | Real (pipeline script) | PET-52 | 18 Dec, retrospective review of #23 | Logic | **Critical** | Fixed | A policy change: the pre-merge review check in Definition of Done item 7 |
| [X-01](#x-01-review-start-without-the-row-lock) | Controlled exercise | PET-67 | 22 Dec | Concurrency | (High if real) | Caught by the concurrency test | Confirms that only the concurrency test guards the lock |
| [X-02](#x-02-wrong-health-assertion-in-ci) | Controlled exercise | PET-76 | 19 Dec | Configuration | (Low if real) | Caught by CI | Confirms the pipeline stops a failing test |

**Severity** is the harm if the defect had reached a release:

- **Critical:** as defined in [Definition of Done item 6](kanban-policies.md#definition-of-done): it breaks a Must requirement, loses or corrupts data, shows an applicant another person's data, or breaks the build or a deployment, on `main`.
- **High:** the same harm, but stopped before it reached `main`.
- **Medium:** a documented API contract breaks, but data stays correct.
- **Low:** no effect on users; it costs development time or gives misleading test results.

**No critical defect is open.** D-04 was the last one. PET-52 fixed it on 25 December, before the release candidate was tagged.

## D-01: a test read the database before Hibernate wrote to it

| | |
| --- | --- |
| Symptom | While making PET-40 green, the database checks in the "start a review" tests failed although the request had succeeded: they read the stored status and history before the change was written. A correct change looked like a failure. |
| Discovery | The green run of PET-40 on 17 December, by Heval with Claude Code. The failing output was not saved; the fix is visible in the diff of the green commit. |
| Affected behavior | Only the tests. The application code was correct. The risk was a wrong "fix" to correct code, or a wrong conclusion from a red run. |
| Requirement | [FR-05](SRS.md#functional-requirements) (Submitted to In Review), FR-08 (history entry) |
| Root cause | `ApplicationReviewEndpointTests` is `@Transactional`, so the MockMvc request runs in the test's transaction. Hibernate keeps the status change in its persistence context until it flushes. The test helpers `storedStatus` and `history` read through `JdbcTemplate`, which goes straight to the database and does not trigger a flush, so they saw the old row. |
| Class | Integration: two ways of reaching the database (JPA and JDBC) in one transaction. |
| Severity | Low |
| Corrective action | `entityManager.flush()` before each JDBC read, with a comment saying why. Commit [`4465579`](https://github.com/hevalsogut/pet-adoption-site/commit/4465579) (PET-40 green), [#28](https://github.com/hevalsogut/pet-adoption-site/pull/28). |
| Regression evidence | PR CI run [50076298167](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50076298167) passed, and so did the `main` run after the merge, [50099019439](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50099019439). |
| Lesson and change | **Lesson:** a transactional test that checks the database through JDBC must flush first, or it tests Hibernate's cache timing and not the behavior. **Change:** later tests use the same flush-then-read helpers, starting with the PET-37 tests the next day ([`fca6c84`](https://github.com/hevalsogut/pet-adoption-site/commit/fca6c84), [`ApplicationWithdrawalEndpointTests`](../src/test/java/com/petadoption/application/ApplicationWithdrawalEndpointTests.java)). |

## D-02: home-check conflicts returned 409 with an empty body

| | |
| --- | --- |
| Symptom | Approving an application without a passed home check returned `409` with no content type and an empty body. The same happened when recording a home check for an application that was not In Review. |
| Discovery | Heval's code review of [#43](https://github.com/hevalsogut/pet-adoption-site/pull/43) (PET-72) on 19 December. The review ran the request through MockMvc on `main` merged with the branch: `Status = 409`, `Content type = null`, `Body =` (empty). The tests passed, because they checked only the status code. |
| Affected behavior | The API contract: every other 409 returns an RFC 9457 problem with `title` and `detail`, as the README and [`architecture.md`](architecture.md) promise. A reviewer in the NFR-03 Swagger run would have seen a bare 409 with no reason. Data stayed correct. |
| Requirement | [FR-05, FR-11 (CHG-1)](SRS.md#functional-requirements), NFR-03 |
| Root cause | The two new checks threw `ResponseStatusException(CONFLICT, ...)`. `ApiExceptionHandler` maps the project's own exceptions to problem details, but not this one, so Spring's default handling sent only the status. |
| Class | Integration: a new code path did not use the project's error-handling contract. |
| Severity | Medium |
| Corrective action | Test first: [`c21bd52`](https://github.com/hevalsogut/pet-adoption-site/commit/c21bd52) added `jsonPath("$.detail")` checks to the conflict tests. Fix: [`1a85adc`](https://github.com/hevalsogut/pet-adoption-site/commit/1a85adc) added `HomeCheckConflictException`, mapped in `ApiExceptionHandler`, and documented the 409 in Swagger. Both by Veli. |
| Regression evidence | The four `$.detail` assertions in [`ApplicationHomeCheckEndpointTests`](../src/test/java/com/petadoption/application/ApplicationHomeCheckEndpointTests.java). PR CI run [50539314849](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50539314849) passed on `1a85adc`. Heval approved on 20 December. |
| Lesson and change | **Lesson:** a status-code assertion alone does not test the error contract. **Change:** the conflict tests now check the problem `detail` ([`c21bd52`](https://github.com/hevalsogut/pet-adoption-site/commit/c21bd52)). |

## D-03: two V2 migrations

| | |
| --- | --- |
| Symptom | Two Flyway migrations had version 2: `V2__create_app_user_table.sql` from PET-39 and the animal-details migration from PET-31. Flyway does not start with two migrations of the same version, so the application would not start. |
| Discovery | On 9 December, right after [#10](https://github.com/hevalsogut/pet-adoption-site/pull/10) (PET-39) merged at 22:08. Heval renamed the PET-31 migration at 22:09, before #14 was merged. No failing run was saved. |
| Affected behavior | Application start-up and every test that loads the Spring context, if it had reached `main`. It did not. |
| Requirement | [FR-01](SRS.md#functional-requirements) (animal details), NFR-04 (the clean build must pass) |
| Root cause | Both branches were started from the same `main` and each took the next free number, V2. PET-39 waited 107 hours between approval and merge ([PET-30 analysis](metrics/bottleneck-analysis-in-review.md#cards-over-24-hours-after-the-action)), so the two branches were open in parallel for days. |
| Class | Configuration |
| Severity | High (the application would not start), caught before `main`. |
| Corrective action | Renamed to `V3__add_animal_details_to_pet.sql` in [`f048e07`](https://github.com/hevalsogut/pet-adoption-site/commit/f048e07), [#14](https://github.com/hevalsogut/pet-adoption-site/pull/14). |
| Regression evidence | PR CI run [48382474360](https://github.com/hevalsogut/pet-adoption-site/actions/runs/48382474360) passed on `f048e07`. Every test run since starts Flyway on the full migration set, so a duplicate version fails the build. |
| Lesson and change | **Lesson:** long-open branches collide on shared numbers. **Change:** the PET-30 analysis named this rework, and the team then agreed to merge on the day of approval ([PET-64 result](metrics/second-improvement-merge-on-approval-day.md), [Definition of Done item 7](kanban-policies.md#definition-of-done)). Reviewers also check that a new migration takes the next free number (for example the V7 check in the #43 review). |

## D-04: a failed deployment can be reported as deployed

| | |
| --- | --- |
| Symptom | If `docker compose up` fails during a test deployment, `scripts/deploy-test.sh` still runs the smoke test. If the old version is still answering on the health endpoint, the script prints "Version ... is deployed to the test environment.", exits 0 and skips the rollback. |
| Discovery | Veli's retrospective review of [#23](https://github.com/hevalsogut/pet-adoption-site/pull/23) on 18 December ([review](https://github.com/hevalsogut/pet-adoption-site/pull/23#pullrequestreview-6417399817)). #23 had been merged without a review. The defect was found by reading the code; it had not been seen in a real run. |
| Affected behavior | The test deployment and its rollback ([deployment.md](deployment.md)), and the release pipeline that runs it. |
| Requirement | NFR-04 and the release-ready rules in the [Definition of Done](kanban-policies.md#definition-of-done) |
| Root cause | The script uses `set -euo pipefail`, but calls `deploy` as the condition of an `if`. Bash ignores `set -e` inside a function called from an `if`, so a failed `compose up` does not stop `deploy`: its result is only the result of the smoke test that follows. Checked again on `main` at `acd6246` on 24 December: the script is unchanged since `f87dabe` (14 December). The shell rule was confirmed the same day with `bash -c 'set -euo pipefail; d(){ false; echo "after failed step"; true; }; if d; then echo "reported OK"; fi'`, which prints both lines. |
| Class | Logic (error handling in the deployment script) |
| Severity | Critical: it can break a deployment and hide it (Definition of Done item 6). |
| Corrective action | PET-52 (Hasan), 25 December: `deploy` checks the `compose up` result itself, says that Compose could not start the version, and returns before the smoke test, so the rollback runs. PET-52's acceptance criteria did not name the fix, so it was added to the card as a comment on 24 December. |
| Regression evidence | [`scripts/tests/deploy-test.test.sh`](../scripts/tests/deploy-test.test.sh), run by CI: [red](tdd-evidence/PET-52-red.txt) with the old script, [green](tdd-evidence/PET-52-green.txt) with the fix. Also reproduced with real containers: for an image that does not exist, the old script printed "Version 9.9.9 is deployed" and exited 0; the fixed one exited 1 and kept the running version ([rehearsal](tdd-evidence/PET-52-rehearsal.txt), steps 5a and 5b). |
| Lesson and change | **Lesson:** a merge without a review let a critical defect onto `main`, and it stayed there unseen for four days. **Change:** PET-65 ([#39](https://github.com/hevalsogut/pet-adoption-site/pull/39)) checked every merged pull request, recorded #23 among the [review exceptions](kanban-policies.md#exceptions) and added the [Definition of Done](kanban-policies.md#definition-of-done). Its item 7 makes the person who merges check the approval and CI on the pull request page first. That check was written after #31, a second merge without an approval. No pull request has been merged without an approval since (see the [PET-64 result](metrics/second-improvement-merge-on-approval-day.md#3-measurement)). |

## X-01: review start without the row lock

**Controlled exercise** (PET-67), not a real defect. Full record: [fault-injection.md](tdd/fault-injection.md).

| | |
| --- | --- |
| Fault | In `ApplicationReviewService.startReview`, `findByIdForUpdate(id)` replaced by `findById(id)`, in a separate worktree and never committed. |
| Symptom with the fault | Two Staff members starting the same review at once both got `200`: "expected 1 successful start, but was 2". |
| Discovery method | Fault injection, three runs of `ApplicationReviewConcurrencyTests`. |
| Affected behavior | FR-05 and FR-08: a review starts only once, with one history entry. |
| Root cause (of the injected fault) | A check-then-write without a lock: both requests read Submitted before either commits. |
| Class | Concurrency |
| Severity if real | High |
| Result | The concurrency test failed 3 of 3 with the fault and passed with the code restored ([fault output](tdd-evidence/PET-67-fault.txt), [restored output](tdd-evidence/PET-67-restored.txt)). |
| Lesson | The 13 sequential tests passed with the fault. Only the concurrency test guards the lock, so it must stay in the suite and must not be made `@Transactional`. |

## X-02: wrong health assertion in CI

**Controlled exercise** (PET-76), not a real defect. Full record: [ci-failure.md](ci-failure.md).

| | |
| --- | --- |
| Fault | `HealthEndpointTests` expected `DOWN` instead of `UP`, on the branch of [#44](https://github.com/hevalsogut/pet-adoption-site/pull/44) only, commit `a03c6fb`. |
| Symptom | CI run [50502698547](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502698547) failed: 265 tests ran and 1 failed. |
| Discovery method | The pipeline. |
| Class | Configuration (pipeline check) |
| Corrective action | Reverted in `fe686cc`. CI run [50502872486](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502872486) passed. |
| Lesson | A red check blocks the merge, and the fault never reached `main`. |

## Other recorded exercises

Fault injections after Green are also recorded for PET-38, PET-37, PET-43, PET-44 and PET-73 in the [TDD evidence log](tdd/README.md#why-each-red-shows-missing-behavior). They show that a test catches a broken rule. They are not separate defects.

## How to add a defect

Add a row to the summary and a section with the same fields: symptom, discovery, affected behavior, requirement, root cause, class, severity, corrective action, regression evidence, and lesson and change. Link the commit, the pull request and the CI run. Label a deliberate fault as a controlled exercise.
