# Fault injection: two people start the same review

This is a **controlled exercise** (PET-67), not a real defect. A correct line of code was broken on purpose to check that a test notices. The fault existed only in a separate git worktree and was never committed.

| | |
| --- | --- |
| Rule | A review can start only once. If two people start the review of the same application at the same time, one succeeds and the other gets `409`. |
| Requirements | [FR-05](../SRS.md#functional-requirements) (only a Submitted application moves to In Review) and FR-08 (one history entry for each committed change) |
| Code | `ApplicationReviewService.startReview` (PET-40) |
| Test expected to catch the fault | [`ApplicationReviewConcurrencyTests`](../../src/test/java/com/petadoption/application/ApplicationReviewConcurrencyTests.java)`.twoStaffStartingTheSameReviewAtOnceMoveItOnlyOnce` |
| Revision | `main` at `9b7bb03` |
| Date | 22 December 2026 |

## The fault

`startReview` reads the application with `findByIdForUpdate`, which locks its row until the transaction ends. The fault reads it without the lock:

```diff
-		AdoptionApplication application = applications.findByIdForUpdate(id)
+		AdoptionApplication application = applications.findById(id)
```

## Results

| Code | Test | Result | Output |
| --- | --- | --- | --- |
| With the fault | Concurrency test, 3 runs | **Failed 3 of 3**: expected 1 successful start, but was 2 | [PET-67-fault.txt](../tdd-evidence/PET-67-fault.txt) |
| With the fault | Sequential tests: `ApplicationReviewEndpointTests` and `ApplicationWorkflowAcceptanceTests` | Passed, 13 of 13: they do not notice the fault | [PET-67-fault.txt](../tdd-evidence/PET-67-fault.txt) |
| Restored | Concurrency test | Passed | [PET-67-restored.txt](../tdd-evidence/PET-67-restored.txt) |
| Never changed (control) | Concurrency test, 3 runs | Passed 3 of 3 | [PET-67-restored.txt](../tdd-evidence/PET-67-restored.txt) |

## Why this test is sensitive to the fault

The rule is a check followed by a write: read the status, check that it is Submitted, then write In Review.

- **With the lock,** the second request waits at the read until the first one commits. It then reads In Review, the state model refuses the change, and the request gets `409`.
- **Without the lock,** both requests can read Submitted before either one commits. Both pass the check and both commit. The application still ends as In Review, so the final status looks correct, but two people were told that they started the review.

The test can see this for three reasons:

1. It sends two requests from two threads that wait for the same start signal, so their reads overlap.
2. It is not `@Transactional`. Each request commits its own transaction, as in production.
3. It counts the successful starts instead of checking only the final status. It also checks that there is exactly one history entry.

The sequential tests start the second review after the first one has committed. The status is already In Review by then, so the check works even without the lock.

## Limits

- The test depends on the two threads overlapping. If one request finished before the other started, the test would pass with the fault. This did not happen in the three runs, but a single green run would be weak evidence.
- The runs use H2 in PostgreSQL mode, like the rest of the test suite, not PostgreSQL itself.
- The exercise covers one lock. Other fault injections are recorded in [PET-43](../tdd-evidence/PET-43-green.txt) (role rule), [PET-44](../tdd-evidence/PET-44-green.txt) (closing competing applications) and [PET-73](../tdd-evidence/PET-73-green.txt) (usernames hidden from Applicants).
