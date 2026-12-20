# Open questions log (simulated)

> **Simulation only.** Each row records an unanswered question and the working assumption used for the exercise.

Opened in the [simulated client meeting on 2 December 2026](2026-12-02-first-client-meeting.md). OQ-6 and OQ-7 were added in the [simulated week 3 client meeting on 17 December 2026](2026-12-17-week-3-client-meeting.md).

| ID | Status | Simulated open question | Simulated working assumption | Confirm with |
| --- | --- | --- | --- | --- |
| OQ-1 | Open | Which details must an applicant provide before submitting? | Require contact details and the selected animal at intake. Staff can request additional case-specific information during review. | Shelter manager |
| OQ-2 | Open | What triggers veterinary input, and who records that the check is complete? | Staff request input when an animal has a flagged health or care concern, record the outcome, and make it available to the manager before finalization. | Shelter manager and veterinarian |
| OQ-3 | Open | What review turnaround should applicants expect? | Acknowledge submission immediately and show the current status. Leave the review deadline open until the shelter confirms staffing capacity. | Shelter manager |
| OQ-4 | Open | How long may an animal remain On Hold, and what should happen if the placement stalls? | Keep the animal On Hold pending staff follow-up. The manager handles stalled holds manually while the team confirms a time limit and release rule. | Shelter manager |
| OQ-5 | Open | Which availability statuses may Applicants see in animal lists, filtered lists, and direct lookups by ID? | Applicants can browse Available animals only. Treat direct lookups as subject to the same visibility rule pending confirmation. Staff and Managers may view other statuses. Applicants can still track their own applications after the animal changes availability. | Shelter manager (simulated) |
| OQ-6 | Open | Can an Applicant see the home check result and note for their own application (CHG-1)? | Applicants see their application status and its reason (`statusReason`), including approval, rejection and closure reasons when present. Only Staff and Managers can read the structured `homeCheck` fields. | Shelter manager (simulated) |
| OQ-7 | Open | Does a home check result expire, for example when an application stays In Review for a long time? | No expiry. The latest result recorded while the application is In Review is used for approval. | Shelter manager (simulated) |
