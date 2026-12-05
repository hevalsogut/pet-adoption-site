# PET-24 requirements baseline pre-review

| Item | Record |
| --- | --- |
| Date | 2026-12-05 (Europe/Istanbul) |
| Prepared by | Codex, which also helped draft the baseline |
| Review status | Preliminary comparison. External reviewer and review date are pending. |
| Reviewed material | [SRS v1.0 at 9a7264c](https://github.com/hevalsogut/pet-adoption-site/blob/9a7264c30ef7280030323551c07a4c7a003fee18/docs/SRS.md), [prioritized requirements](../prioritized-requirements.md), [simulated open questions](../meetings/open-questions.md), and relevant Jira cards. |

All 14 requirements in the prioritized baseline appear in SRS v1.0 and have a traceability entry. The SRS labels the CR-1 through CR-3 decisions as simulated and carries forward the four working assumptions. The findings below are questions and proposed edits for the external reviewer and project team to consider.

## Findings and decision log

| ID | Evidence and consequence | Proposed action | Team decision |
| --- | --- | --- | --- |
| B-01 | **Applicant visibility.** FR-01 defines a list filter and a by-ID read. The SRS states the PET-33 assumption only for browsing. A direct URL or explicit status filter could expose a record outside the intended Applicant view. | Ask whether Available-only visibility applies to the list and direct lookup. Pending confirmation, test anonymous and Applicant access separately and agree on the response for a known but hidden animal. Preserve the Applicant's access to their own application status. | Pending |
| B-02 | **Stalled holds.** OQ-4 assumes a Manager will handle stalled placements. The proposed application model in PR #12 has no path to resolve the last Approved application except a successful placement. Manual follow-up alone does not define a transition. | Confirm how Staff should escalate a stalled case and whether a Manager may cancel the approval, with a reason, before making the animal Available again. Document the agreed transition and verify it in the animal and application state models together. | Pending |
| B-03 | **Rejected finalization audit.** FR-07 requires no application or animal state change on a losing attempt. FR-08 prohibits a status-change entry on failure. PET-45 requires a record of the rejected attempt. The distinction is present in the tickets but left implicit in the SRS. | State that a losing attempt can be logged separately from status-change history. Test that one finalization succeeds, the loser returns 409, the domain state stays consistent, and the rejected attempt is auditable as specified in PET-45. | Pending |
| B-04 | **Latency measurement.** NFR-02 sets the sample count and p95 target. It does not specify how to keep each submission eligible after earlier samples create open applications or how to handle unsuccessful requests. | Use eligible animals or distinct Applicant/animal pairs for each measured submission. Confirm expected response codes and report any errors alongside p95 so a fast rejection cannot satisfy the submission target. | Pending |

## External review handoff

- Select an instructor or another project team and confirm a slot in the 5–11 December review window.
- Share the SRS and prioritized requirements together. Ask the reviewer to check scope, contradictions, and testability, and to note any issues independently of the suggestions above.
- Record the reviewer's name or team, date, and findings here. For each finding, record Accepted or Rejected and the reason. Apply accepted changes to the SRS and traceability table, and link the update commit.

No decision on the findings has been recorded yet.
