# PET-24 requirements baseline review

| Item | Record |
| --- | --- |
| Date | 2026-12-05 (Europe/Istanbul) |
| Reviewer | Codex, at the request of the Jira assignee. Codex also helped draft the SRS. |
| Review type | AI-assisted review. Instructor or peer-team review and approval are pending under the current Jira criterion. |
| Reviewed material | [SRS v1.0 at 9a7264c](https://github.com/hevalsogut/pet-adoption-site/blob/9a7264c30ef7280030323551c07a4c7a003fee18/docs/SRS.md), [prioritized requirements](../prioritized-requirements.md), [simulated open questions](../meetings/open-questions.md), and related Jira cards. |
| Updated material | [SRS v1.1](../SRS.md) |

All 14 baseline IDs appear in the SRS with traceability. The SRS carries forward OQ-1 through OQ-4 and identifies the CR-1 through CR-3 decisions as simulated.

## Findings and decisions

| ID | Finding | Decision and reason | SRS action |
| --- | --- | --- | --- |
| B-01 | The provisional Available-only rule did not expressly cover direct lookups or explicit filters. | **Accepted.** Apply the same visibility assumption at each read entry point so changing the lookup method does not expose other records. The final response for known but hidden records remains open. | Clarified the assumption and verification cases for FR-01 and PET-33. |
| B-02 | A Manager can follow up on a stalled hold, but the current state model has no agreed path for resolving the last Approved application before releasing the hold. | **Accepted as an open requirement.** A cancellation transition would define new product behavior, so it needs confirmation before implementation. | Updated OQ-4 with the unresolved transition and kept manual follow-up as the working assumption. |
| B-03 | PET-45 calls for a rejected-attempt record, while FR-08 addresses committed status changes. The SRS left the distinction implicit. | **Accepted.** A failed attempt must be auditable without changing application or animal state or adding a status-change entry. | Clarified FR-08 and the FR-07 verification trace for PET-45. |
| B-04 | NFR-02 did not specify sample eligibility, expected responses, or how errors affect the latency result. | **Accepted.** Fast errors and duplicate applications cannot demonstrate successful browsing or submission performance. | Added eligibility, expected responses, error reporting, and complete-sample criteria to NFR-02 and its test trace. |

These decisions apply to this AI-assisted review. Record any external reviewer, date, and additional findings here if an instructor or peer team reviews the baseline.
