# Week 4 client meeting (simulated, AI-played client)

> **Simulation only.** No real client took part. Claude Code played the shelter manager in a Claude Code session. Hasan ran the meeting and took every team decision. The client's statements below are the positions Claude Code put forward in that role, and Hasan accepted each of them as written. The workflow demo was real: it ran against the application built from `main`.

- **Date.** 21 December 2026, evening (Europe/Istanbul).
- **Participants.** Hasan (facilitator, team decisions, note-taker). Claude Code (simulated shelter manager). Heval and Veli did not attend; they review these notes in the pull request.
- **Purpose.** Show the integrated workflow on the working increment, collect feedback while it can still change the product before 24 December, and revisit the open questions (PET-63).
- **Input.** [Workflow demo script](2026-12-21-workflow-demo.md), [open questions log](open-questions.md), [requirements change log](../requirements-change-log.md) (CHG-1 and finding PET-26-03), SRS 1.5.

## Workflow demo

The demo followed the [demo script](2026-12-21-workflow-demo.md) on a clean Docker Compose stack from `main` at `1b8f6a7`. All 18 steps were run in Swagger UI in Chrome between 19:30 and 19:32. Claude Code operated Swagger UI at Hasan's request: for each step it set the user with **Authorize**, then used **Try it out** and **Execute**. Every step returned the status and body the script expects:

| Part | What was shown | Result |
| --- | --- | --- |
| Luna, main flow | Staff creates Luna and Milo. The applicant lists both and submits for Luna. Staff starts the review, records a Passed home check and approves with a reason. Luna goes On Hold. The Manager finalizes: the application is Finalized with "Adoption completed", and Luna is Adopted. The applicant sees the full history, newest first. | `201`, `200` at every step as expected |
| Luna, refusals | A duplicate submission, approval before the home check, approval by the applicant, finalization by Staff, and a second finalization | `409`, `409`, `403`, `403`, `409`; nothing changed |
| Milo, rejection | The applicant submits, Staff starts the review and rejects with a reason without a home check. The applicant sees the reason. Milo stays Available. | `201`, `200`, `200` |

## Simulated discussion and findings

- **Simulated: shelter manager, on the demo.** The workflow matches how the shelter works: quick intake, review with a home visit, approval with a reason, and the Manager's final placement. The refusals show that a step can't be skipped.
- **Simulated: shelter manager, on the history.** The history shows "actorId: 2" for the person who acted. Staff and Managers read this record when they check a decision, and they need to see who acted by name.
- **Hasan, on error answers.** In the demo, `403` answers have Spring's default body (`timestamp`, `status`, `error`, `path`), while `400` and `409` answers are problem responses with a `detail`. Swagger UI marks the `403` and `409` answers as "Undocumented", because the API documentation lists only the success answers.
- **Hasan, on what the demo does not show.** The database has one Applicant account, so the closure of a competing application with "animal placed" can't be shown through the API. It is covered by `ApplicationClosureOnFinalizationTests` (PET-44), and the Luna end-to-end test (PET-50) will cover it.
- **Simulated: shelter manager, on the open questions.** See the decisions below.

## Simulated decisions and follow-up

| ID | Decision | Follow-up |
| --- | --- | --- |
| D1 | **Simulated: the demonstrated workflow is accepted.** | None |
| D2 | **Simulated: OQ-1 answered.** Contact details and the selected animal are enough at submission. Staff ask for anything else during the review and the home check. | OQ-1 closed. No requirement change: the working assumption stands. |
| D3 | **Simulated: OQ-2 answered, and FR-10 is deferred after the MVP.** Veterinary checks stay outside the system for now. If a vet's advice matters for a placement, Staff mention it in the home check note. | OQ-2 closed. **[CHG-2](../requirements-change-log.md#change-requests)** in the change log: defer FR-10. Impact analysis, SRS version and models: PET-73. |
| D4 | **Simulated: OQ-3 answered.** No review deadline in the system for the MVP. Applicants see the current status of their application. | OQ-3 closed. No requirement change. |
| D5 | **Simulated: OQ-4 partly answered.** The Manager follows up an animal that has been On Hold for 14 days, by hand. There is no automatic release, and the transition that releases a stalled hold stays outside the MVP. | OQ-4 stays open for the release transition only. No requirement change in the MVP. |
| D6 | **Simulated: OQ-6 and OQ-7 confirmed.** Applicants do not see the home check result or note. A result does not expire. | OQ-6 and OQ-7 closed. The working assumptions are already implemented (PET-72). |
| D7 | **Simulated: earlier home check results need not be kept in the MVP** (finding PET-26-03). The latest result and its note are enough, because the note can say what changed. | Change log note on PET-26-03 updated. No requirement change. |
| D8 | **Simulated: show the actor's username in the status history.** | **[CHG-3](../requirements-change-log.md#change-requests)** in the change log, proposed. Whether to accept it as the second requirement change is decided in PET-73 on 22 December, together with the PET-60 findings. |
| D9 | **Team: error answers are not a requirement change.** A `403` with a problem response and documented `403`/`409` answers in Swagger UI are a consistency improvement of the API. | Hasan asks Heval for a card. It does not block the demo. |
| D10 | **Team: the final demo (PET-55) uses two Applicant accounts**, so that the closure of a competing application can be shown. NFR-01 already plans a second synthetic Applicant account for the release candidate. | PET-51 (NFR-01 seed), PET-55 |

Requirement references: [PET-63](https://hevalsogut.atlassian.net/browse/PET-63), [PET-73](https://hevalsogut.atlassian.net/browse/PET-73), [PET-26](https://hevalsogut.atlassian.net/browse/PET-26), [PET-55](https://hevalsogut.atlassian.net/browse/PET-55).
