# PET-45: reject a second finalization

This cycle implements the sequential rejection and database guard in [FR-07 and FR-08](../SRS.md#functional-requirements). It starts from the [competing applications for Luna](../SRS.md#sc-03-competing-applications-for-luna) after PET-44.

| Step | Commit | Verification |
| --- | --- | --- |
| Red | `8f59460` | Three new tests failed on the old implementation. Both second-attempt routes returned generic transition errors, and the database accepted a second Finalized row for Luna. |
| Green | `2ad4d0c` | The second-attempt API returns 409 with a placement-specific reason, and it writes a separate audit row with actor and time. A database constraint prevents duplicate finalizations for one animal. All 27 targeted tests passed. |
| Refactor | `23b4210` | Isolated the locked, audit-only refusal before any status change. The first full run found two old tests that wrote Finalized directly without the new marker. Commit `5c19c5e` updates those fixtures while keeping the original API assertions. |

## Expected outcomes

- If Luna is Adopted and applicant A's application is Finalized, attempting to finalize applicant B's Approved application returns 409. Luna remains Adopted, A remains Finalized, and B remains Approved. The attempt adds one row to `finalization_rejection` and creates no status history entries.
- A competitor already closed by a successful placement also returns 409. Its closure reason and history remain unchanged, and the rejected attempt is recorded separately.
- V8 backfills the marker for existing Finalized rows. The check constraint ties that marker to Finalized status, and the unique constraint allows one marked row per animal. The database test also verifies that an application for a different animal can be Finalized.
- The full regression suite exercises the existing approval and finalization paths. PET-46 tracks the separate test for two simultaneous finalizations.

See the [red output](../tdd-evidence/PET-45-red.txt) and [green and refactor output](../tdd-evidence/PET-45-green.txt).
