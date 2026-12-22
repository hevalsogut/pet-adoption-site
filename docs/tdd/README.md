# TDD evidence log

PET-66. The course guide (section 7) asks for at least max(5, team size) = **5** documented Red-Green-Refactor cycles, with at least one from each student. This log lists **8** cycles: 3 from Heval, 2 from Hasan and 3 from Veli. Each cycle links to the output saved when it ran, and each Red commit is on `main`.

## How to read a cycle

- **Red** is the commit that adds the tests, and the saved output of a run on that commit before any implementation existed. Every Red below fails on **assertions** (wrong status, missing JSON field, wrong row count, missing exception). None fails on a compile error or on the environment.
- **Green** is the commit that adds the implementation, and the saved output of the passing run.
- **Refactor** is a separate commit, or the reason there is none. Where the author did not record a reason, this log says so and does not supply one.
- The output files are in [`docs/tdd-evidence/`](../tdd-evidence/). Every Red file names its commit and the command it ran. Not every Green file names its commit, so the Green commits are given in the table below.

Two kinds of Red appear, and one cycle has both:

- **Behavioral Red:** the endpoint already exists, but it does the wrong thing. Example: finalization succeeds but leaves the competing application open. This shows the missing rule directly. Cycles 3, 5, 7 and 8.
- **Missing-route Red:** the endpoint does not exist yet, so Spring answers `404` where the test expects `200`, `400`, `403` or `409`. The assertion fails because the behavior is missing, but on its own it does not show that each rule is tested. For these cycles (1, 2 and 4), a **fault injection** after Green broke one rule on purpose and showed that a test catches it.
- **Mixed:** cycle 6 (PET-72). One of its 23 failures is behavioral: the existing approval endpoint approved without a home check. The other 22 are `404` from the new home-check route.

## Cycles

| # | Student | Card | Requirement | Red | Green | Refactor |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Heval | PET-38 | FR-04 | `7d49799`: 9 of 12 failed ([output](../tdd-evidence/PET-38-red.txt)) | `e39b4a8`: 12 of 12 ([output](../tdd-evidence/PET-38-green.txt)) | None, see below |
| 2 | Heval | PET-37 | FR-04 | `fca6c84`: 14 of 18 failed ([output](../tdd-evidence/PET-37-red.txt)) | `ad805b3`: 18 of 18 ([output](../tdd-evidence/PET-37-green.txt)) | None, see below |
| 3 | Heval | PET-44 | FR-06, FR-08 | `daef464`: 4 of 9 failed ([output](../tdd-evidence/PET-44-red.txt)) | `93ef04b`: 53 of 53 in the affected classes ([output](../tdd-evidence/PET-44-green.txt)) | None, see below |
| 4 | Hasan | PET-43 | FR-06 | `e0bcf02`: 13 of 15 failed ([output](../tdd-evidence/PET-43-red.txt)) | `2b26f7d`: 15 of 15 ([output](../tdd-evidence/PET-43-green.txt)) | None, see below |
| 5 | Hasan | PET-73 | FR-08 (CHG-3) | `05004b2`: 4 of 12 failed ([output](../tdd-evidence/PET-73-red.txt)) | `b72706f`: 28 of 28, full build 307 ([output](../tdd-evidence/PET-73-green.txt)) | None, see below |
| 6 | Veli | PET-72 | FR-05, FR-11 (CHG-1) | `364ddca` (tests added in `df32c5a`): 23 of 29 failed ([output](../tdd-evidence/PET-72-red.txt)) | `5fab96f`: full build 286 ([output](../tdd-evidence/PET-72-green.txt)) | None, see below |
| 7 | Veli | PET-45 | FR-07, FR-08 | `8f59460`: 3 of 11 failed ([output](../tdd-evidence/PET-45-red.txt)) | `2ad4d0c`: 27 of 27 ([output](../tdd-evidence/PET-45-green.txt)) | `23b4210`, fixtures `5c19c5e` |
| 8 | Veli | PET-46 | FR-07 | `e2a7c91`: 1 of 19 failed ([output](../tdd-evidence/PET-46-red.txt)) | `9ce2ec8`: full build 302 ([output](../tdd-evidence/PET-46-green.txt)) | None, see below |

## Why each Red shows missing behavior

1. **PET-38, list and read own applications.** `GET /api/applications/mine` and `GET /api/applications/{id}` did not exist, so all 9 failures are `404` where `200` or `403` was expected (missing route). Three tests passed in Red without an implementation: two because `404` was already the right answer (`unknownApplicationGetsNotFound` and `anotherApplicantGetsNotFoundForAnApplicationTheyDoNotOwn`), and one because the security filter already answered `401` (`requestsWithoutValidCredentialsGetUnauthorized`). A fault injection after Green showed that one of them guards the ownership rule: with the owner filter replaced by `true`, `anotherApplicantGetsNotFoundForAnApplicationTheyDoNotOwn` failed with `expected 404 but was 200`.
2. **PET-37, withdraw an own application.** `POST /api/applications/{id}/withdraw` did not exist, so the 14 failures are `404` where `200`, `400`, `403` or `409` was expected (missing route). Four tests passed in Red because `404` or `401` was already correct. Fault injection after Green: with the ownership filter replaced by `true`, two tests failed (`expected 404 but was 200`, and `expected 404 but was 409`).
3. **PET-44, close competing applications on finalization.** Behavioral. Finalization already existed and succeeded, but did not do the new parts. Two failures show the other applications staying open: the affected applicant saw `expected CLOSED but was IN_REVIEW`, and in the race test `expected CLOSED but was APPROVED`. The other two stopped earlier, on the finalized application itself: it had no "Adoption completed" reason (`reason` was `null`), so those tests never reached their closure assertions. The five tests that passed in Red describe what must not change, such as ended applications keeping their status. Two fault injections after Green: locking an application before the animal made the race test deadlock (failed 3 of 3), and closing ended applications too made `endedApplicationsKeepTheirStatusAndGetNoHistory` fail.
4. **PET-43, Manager finalization.** `POST /api/applications/{id}/finalize` did not exist, so the 13 failures are `404` where `200`, `403` or `409` was expected (missing route). Fault injection after Green: widening the role rule to `hasAnyRole('STAFF', 'MANAGER')` made `onlyTheManagerCanFinalize` fail with `expected 403 but was 200`.
5. **PET-73, actor username in the history.** Behavioral. The history endpoints existed but returned only `actorId`: `No value at JSON path "$[0].actorUsername"` for Staff and Manager. The Applicant test passed in Red, because the field did not exist for anyone yet. A fault injection after Green showed it guards the rule: showing the username to Applicants made `applicantDoesNotSeeUsernamesInTheirOwnApplicationHistory` fail.
6. **PET-72, home check before approval (CHG-1).** Mixed. One failure is behavioral and shows the changed rule: the existing approval endpoint approved without a home check, `approvingWithoutAHomeCheckChangesNothing` `expected 409 but was 200`. The other 22 failures are `404` from the new `PUT /home-check` route, which the tests call directly or, after the revised approval fixtures, before approving. `df32c5a` added the tests and `364ddca` revised the fixtures two minutes later. The saved Red run is on `364ddca`. Details in [requirement-change-1.md](requirement-change-1.md).
7. **PET-45, reject a second finalization.** Behavioral. The second attempt returned a generic transition error instead of the placement-specific `409` detail, and the database accepted a second Finalized row for the same animal (`Expecting code to raise a throwable`). Details in [pet-45-second-finalization.md](pet-45-second-finalization.md).
8. **PET-46, optimistic locking for animals.** Behavioral. A stale edit of an animal overwrote a committed status change: `staleAnimalEditCannotOverwriteACommittedStatusChange`, `Expecting code to raise a throwable`. The race test for two finalizations already passed in Red, because finalization has locked the animal row since PET-43 (`2b26f7d`), which already serialized them. The output file says so.

## Refactor steps

- **PET-45 (Veli):** `23b4210` moved the audit-only refusal before any status change. The first full run then found two old tests that wrote Finalized directly, and `5c19c5e` updated those fixtures. The full build passed with 298 tests.
- **PET-38, PET-37 and PET-44 (Heval):** no refactor commit, because the Green code added no duplication to remove:
  - PET-38 puts both reads and the ownership filter in one new class, `ApplicationQueryService`, which the two endpoints share.
  - PET-37 adds one method, `ApplicationService.withdraw`, that reuses the existing row lock (`findByIdForUpdate`) and the history service (`changeApplicationStatus`).
  - PET-44 changed the lock order in approval and finalization as part of Green. The later commit `9cdab8e` changes only SRS references.
- **PET-43 (Hasan):** none. In Hasan's words in the review of [#56](https://github.com/hevalsogut/pet-adoption-site/pull/56): "The new code was one short service method that reused the existing lock and history methods, so there was no duplication to remove."
- **PET-73 (Hasan):** none. Recorded in [`PET-73-green.txt`](../tdd-evidence/PET-73-green.txt): "Refactor: none needed. The change is one field and one condition."
- **PET-72 (Veli):** none. In Veli's words in the review of [#56](https://github.com/hevalsogut/pet-adoption-site/pull/56): "The Green implementation in `5fab96f` reused the existing application row lock and status/history flow, adding the Passed check before the approval mutation. `c21bd52` and `1a85adc` are a separate test-first review fix for the observable HTTP 409 Problem Details response."
- **PET-46 (Veli):** none. In Veli's words in the same review: "After the tests in `e2a7c91`, `9ce2ec82` added the animal version field and migration and mapped stale writes to HTTP 409 in the existing exception handler. The finalization service and its existing lock order were unchanged. The recorded Green run passed all 302 tests."

## Reachability of the Red revisions

The pull requests are merged with merge commits, not squashed, so every Red commit stays on `main`. Checked on 22 December 2026 on `main` at `13a0a01` (the merge of #55):

```sh
for c in 7d49799 fca6c84 daef464 e0bcf02 05004b2 df32c5a 364ddca 8f59460 e2a7c91; do
  git merge-base --is-ancestor $c main && echo "$c reachable"
done
```

All nine commits were reachable, and so were the Green commits and the PET-45 refactor commits (`23b4210`, `5c19c5e`). Keep merging with merge commits. A squash merge would drop the Red commit from `main` (as the PET-73 PR description also notes).

## Limits

- Cycles 1, 2 and 4 have missing-route Reds. Their single rules are shown by fault injection after Green, not by the Red run itself.
- Cycle 6 (PET-72) is mostly missing-route: only one of its 23 failures shows the changed rule, and no fault injection was recorded for it.
- PET-46's Red covers only the stale edit. Its race test was already green, so it is a regression guard, not a TDD Red.
- The runs used H2 in PostgreSQL mode, like the rest of the test suite.
- Red and Green are close together: the Red and Green commits are 1½ to 4 minutes apart, and where both run times are saved (PET-37, PET-38, PET-43, PET-44, PET-73) the runs are 29 to 100 seconds apart. This is because the implementations were written with an AI assistant (see the notes in the output files and [ai-assistance.md](../ai-assistance.md)). The order of commits and runs is what the log shows, not how long the work took.
