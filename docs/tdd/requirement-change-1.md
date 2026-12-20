# CHG-1: home check before approval

PET-72 implements the approved [CHG-1 change](../requirements-change-log.md#chg-1-home-check-before-approval) to the approval rule from PET-41.

## Original and approved criteria

The [SRS before CHG-1](https://github.com/hevalsogut/pet-adoption-site/blob/3e0da0e99cbc9dfaa025b9938add41641149e04e/docs/SRS.md#functional-requirements) defined the original FR-05 criterion as follows.

> Staff or Managers can move Submitted applications to In Review, then approve or reject with a reason. Approval makes the animal On Hold. Record decision actor, time, and reason. Missing reasons and invalid source states cannot save a decision.

The [approved change](https://github.com/hevalsogut/pet-adoption-site/blob/f388596/docs/requirements-change-log.md#new-and-changed-rules) states the new criterion.

> Approval additionally requires a recorded home check result of `PASSED`. Without a result, or with `FAILED`, approval returns 409 and neither the application, the animal nor the history changes. Rejection does not need a home check.

FR-11 lets Staff and Managers record or replace a Passed or Failed result for an application in review. The write stores the note, actor and time without a status change. The latest record is used with no expiry. The applicant's API response omits the result and note, following OQ-6 and OQ-7.

## Tests changed before implementation

- [`df32c5a`](https://github.com/hevalsogut/pet-adoption-site/commit/df32c5a4fcd3f46d28df890f06bcb8e96bfe4bb6) added the endpoint tests. `approvingWithoutAHomeCheckChangesNothing` expected 409 and received 200 from the old implementation. The first run had 18 assertion failures in 20 tests, with no errors.
- [`364ddca`](https://github.com/hevalsogut/pet-adoption-site/commit/364ddca7f94124878ab687611a10f1872e8fc4c4) revised the approval fixtures and added checks for role-specific visibility and invalid result input. The [combined red run](../tdd-evidence/PET-72-red.txt) had 23 assertion failures in 29 tests. The old approval still returned 200 without a check.
- The successful cases in `approvalChangesBothStatusesAndRecordsTheActor` and `aSecondApprovalOnTheSameAnimalKeepsItsExistingHold` previously approved using a reason alone. Their setup now records Passed via the API, preserving the status and history assertions.
- `unavailableAnimalRollsBackApplicationAndHistory` now records Passed first to reach the animal transition and verify its rollback. No old test was removed. The existing finalization fixtures still exercise applications already Approved before the migration.

## Implementation and regression

- `PUT /api/applications/{id}/home-check` validates the result and note and uses the application's row lock, shared with approval and rejection. Approval reads the current result while holding the lock and requires Passed before changing either status.
- Flyway V7 adds nullable result, note, actor and time columns and checks that a record is complete. Existing applications retain their current statuses. Staff and Managers can read a recorded check in the existing application detail response.
- On 19 December 2026 using JDK 21 on Windows, `mvnw.cmd -B -ntp clean verify` ran **286 tests** with zero failures, errors or skips. All 21 home-check endpoint tests and all 8 approval endpoint tests passed. See the [green run output](../tdd-evidence/PET-72-green.txt).

## PR review follow-up

Commit `c21bd52` adds Problem Details assertions for approval without a Passed check and for recording a check outside In Review. The test-first run failed nine cases because the content type was absent. Both conflicts now use the existing HTTP 409 problem handler with a title and a specific detail. The full clean verification passed again with 286 tests and no failures, errors or skips.
