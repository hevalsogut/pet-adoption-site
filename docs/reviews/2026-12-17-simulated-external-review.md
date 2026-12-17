# PET-60 simulated external requirements review

| Item | Record |
| --- | --- |
| Date | 17 December 2026 (Europe/Istanbul) |
| Reviewer | Codex, simulating an external reviewer at Veli's request. Codex previously helped prepare the SRS. |
| Baseline | [SRS v1.2 at 9428d12](https://github.com/hevalsogut/pet-adoption-site/blob/9428d1255006c3f0ee832e7bf4c010f2fb8aa9bf/docs/SRS.md) and its referenced models and Jira cards. |
| Review status | Simulated review complete. On 17 December 2026, Veli reported that the instructor accepted the simulation for PET-60. |

## Review against the seven criteria

| Criterion | Assessment |
| --- | --- |
| Validity | The main adoption path traces to the simulated client decisions CR-1 through CR-3. FR-10 and OQ-2 need a clearer rule for when an outstanding veterinary check should stop finalization. |
| Consistency | FR-06 leaves “open applications” implicit even though the PET-22 state model defines them. FR-07 needs to specify which transaction is responsible for the competing record's final state. |
| Completeness | The primary actors, workflows, and exclusions are listed. Requirement metadata and evaluable conditions for NFR-03 still need PET-70. |
| Realism | The SRS limits the MVP to available roles and uses synthetic data. The usability end point depends on finalization being available, so it can only be recorded against a build with that flow. |
| Verifiability | NFR-02 specifies data volume, expected response codes, sample count, and p95. NFR-03 needs observable participant and success criteria. |
| Comprehensibility | Roles and status names are understandable. Listing the open application states next to the rule that closes them would remove a cross-reference readers currently need to follow. |
| Traceability | The SRS maps FR and NFR IDs to tickets and verification. Several implemented checks still show “Planned” and should link to verified evidence and its revision. |

## Findings and recommended dispositions

The dispositions below are recommendations from the simulation. Team decisions and any actual external feedback are pending.

| ID | Finding | Recommended disposition and reason | Follow-up |
| --- | --- | --- | --- |
| R-01 | FR-06 uses “open applications” without listing which states count. PET-22 includes Submitted, In Review, and Approved. | Accept a clarification in the SRS so the closure rule and tests have the same interpretation. | [PET-70](https://hevalsogut.atlassian.net/browse/PET-70) and [PET-50](https://hevalsogut.atlassian.net/browse/PET-50). |
| R-02 | FR-07 says the rejected request makes no state change. In a race, the winning request can still close the losing application under FR-06. | Accept a clarification. Assert that the losing transaction creates no writes of its own and that the final database state can include closures made by the winner. This follows the existing rule. | [PET-45](https://hevalsogut.atlassian.net/browse/PET-45), [PET-46](https://hevalsogut.atlassian.net/browse/PET-46) and [PET-50](https://hevalsogut.atlassian.net/browse/PET-50). |
| R-03 | FR-10 says Managers can consult a veterinary outcome. The use-case model and OQ-2 leave the handling of an outstanding requested check unresolved. | Defer new behavior until a simulated client decision confirms whether a requested check blocks finalization and what evidence is sufficient. | [PET-63](https://hevalsogut.atlassian.net/browse/PET-63) and OQ-2. |
| R-04 | NFR-03 does not specify participants, success criteria, or how to report failures. | Accept explicit measures under the existing scope. Record participant role, build revision, completed tasks, failures, and any assistance. Agree the threshold before testing the release candidate. | [PET-70](https://hevalsogut.atlassian.net/browse/PET-70) and [PET-51](https://hevalsogut.atlassian.net/browse/PET-51). |
| R-05 | FR-03, FR-05, and FR-08 still say their evidence is planned, although merged changes provide verification for parts of those requirements. | Accept an evidence update referencing the merged revision and test output. Record coverage for each check separately so that any untested part stays visible. | [PET-70](https://hevalsogut.atlassian.net/browse/PET-70) and [PET-54](https://hevalsogut.atlassian.net/browse/PET-54). |

## Handoff

If SRS v1.3 changes these findings, compare the new revision and update the affected follow-up cards. PET-73 still requires feedback from an eligible source under its own acceptance criteria.

## SRS v1.3 follow-up

On 17 December 2026, Codex compared [SRS v1.3](https://github.com/hevalsogut/pet-adoption-site/blob/f388596fa7710f3f8f33fe089a7dbddeef1da7fb/docs/SRS.md) with the reviewed v1.2. CHG-1 adds a recorded Passed home check as an approval precondition, introduces FR-11, and maps its verification to PET-72. Rejection still requires a reason and needs no home check. The new rule is documented and testable, with implementation and regression evidence pending in PET-72.

- R-01 and R-02 remain applicable. CHG-1 leaves competing closures and single finalization unchanged.
- R-03 remains open. The veterinary check is separate from the home check and still follows OQ-2.
- R-04 and R-05 remain applicable. The usability threshold remains open, and the traceability table identifies the new test cases as planned.
- The usability run and approval scenarios should record a Passed home check before approval once PET-72 is available.
