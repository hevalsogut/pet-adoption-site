# Week 3 client meeting (simulated)

> **Simulation only.** The attendance, dialogue, findings, and decisions below describe a role-play for PET-59. The change request itself is real: it is the course instructor's change challenge (course guide, Topic 16), recorded as CHG-1.

- **Date** — 17 December 2026 (Europe/Istanbul)
- **Simulated participants** — shelter manager (client), requirements lead (facilitator and note-taker), backend developer, and QA reviewer
- **Purpose** — Present the approved requirement change CHG-1 and its impact analysis, and record the client's decision.
- **Input** — [Requirements change log](../requirements-change-log.md), CHG-1, and SRS 1.3 (FR-05 changed, FR-11 new)

## Change request presented

| ID | Team presentation | Source |
| --- | --- | --- |
| CHG-1 | Before Staff or a Manager approves an application, a home check result must be recorded for it. Only a Passed result allows approval. Without a result, or with a Failed one, approval returns 409 and nothing changes. Rejection needs no home check. | Course instructor's change challenge (Topic 16). Counts as an approved change. |

The team showed the impact analysis: the approve rule from PET-41 changes, one new endpoint and migration are needed, and the tests for later cards (PET-43 to PET-46, PET-50) record a Passed home check before approving. The implementation and regression tests are PET-72, due 20 December.

## Simulated discussion and findings

- **Simulated — shelter manager.** A home visit before placement is something the shelter wants for every application, not only flagged cases. Recording it in the system means an approval cannot skip it.
- **Simulated — shelter manager.** Staff normally do the visit. A Manager can also record the result.
- **Simulated — QA reviewer.** A Failed home check should not reject the application by itself. Staff may want to check again after the applicant fixes a problem, so recording again while In Review replaces the earlier result. Staff reject with a reason when the case is over.
- **Simulated — backend developer.** Recording the check does not change the application status, so it is not a status-change entry. The stored actor and time are its audit record. The veterinary check (FR-10) stays separate and targeted.
- **Simulated — shelter manager.** The question of whether the applicant sees the home check note, and whether a result expires, can wait. Neither blocks the change.

## Simulated decisions and follow-up

| ID | Decision | Follow-up |
| --- | --- | --- |
| D1 | **Simulated — CHG-1 accepted** as written in SRS 1.3 (FR-05 changed, FR-11 new). | Change log updated. Implementation in PET-72. |
| D2 | **Simulated — A Failed home check does not reject the application automatically.** Staff reject with a reason, or record a new result while the application is In Review. | Already in FR-11. Covered by PET-72 tests. |
| D3 | **Simulated — The home check is shown in the next client meeting** on 21 December as part of the workflow demo (submit → review → home check → approve → finalize). | PET-63 |
| D4 | **Simulated — Applicant visibility of the result and expiry of a result stay open.** | [OQ-6 and OQ-7](open-questions.md), with working assumptions |

Requirement references — [CHG-1 / PET-25](https://hevalsogut.atlassian.net/browse/PET-25), [PET-72](https://hevalsogut.atlassian.net/browse/PET-72), [PET-63](https://hevalsogut.atlassian.net/browse/PET-63).
