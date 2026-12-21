# Risk register

Risks R1–R6 come from the project proposal (section 5). The team reviews this register at every weekly checkpoint.

## Risks

| ID | Risk | Likelihood | Impact | Owner | Mitigation | Status |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Scope too large for 3 people in 5 weeks | High | High | Heval | Keep the 5 core capabilities; deferred features enter only after the core is accepted. Day-by-day plan with due dates in Jira (17 December) | Open |
| R2 | CI or Docker setup delays feature work | Medium | Medium | Hasan | Basic CI pipeline in the first days of week 1; Docker added in week 2–3 | Closed (17 December): CI runs on every pull request since 3 December; Docker, Compose and the release workflow are on `main` since 14 December (v0.1.0) |
| R3 | Concurrent finalization creates two placements | Medium | High | All | Database constraint plus optimistic locking, covered by an integration test (PET-45, PET-46, due 21–22 December). Row locks already protect submission and review start (PET-36, PET-40) | Open |
| R4 | Simulated client unavailable for weekly feedback | Medium | Medium | Veli | Log open questions and assumptions; ask another team for the independent review. Both client meetings so far (2 and 17 December) were simulated, and the PET-24 and PET-60 reviews were AI-assisted simulations: the 21 December meeting (PET-63) had an AI-played client ([notes](meetings/2026-12-21-client-meeting.md)); outside feedback for PET-73 | Open |
| R5 | Board not updated in real time, making flow metrics unreliable | High | Medium | Heval | Card moves are part of the Done policy; daily board check. Happened in weeks 2 and 3 (cards moved at the end of the work); action from 17 December: move to In Progress at the first commit | Open |
| R6 | Exam period and end-of-year holidays reduce availability | High | Medium | All | Front-load core work; keep 31 December and 1 January as buffer before the deadline | Open |
| R7 | Late project start (28 November instead of 16 November 2026) shortened the schedule from 6 weeks to 5, so a delay in one week can push later checkpoints past the 1 January 2027 deadline | Medium | High | Heval | The team plans to finish on 24 December, which leaves a week before the 1 January deadline. The Medium likelihood holds only while that plan holds (see R8); if the plan slips, raise R7 back to High. Compare progress with the Jira due dates every day | Open |
| R8 | The 24 December plan needs 30 cards from 19 to 24 December, 5 a day: 1.4 times the week 3 rate (14 cards in 4 days) and about 4 times the week 2 rate | High | High | Heval | Most remaining cards are small documentation tasks. Every card has an owner and a due date; reviews come before new work; merge on the day of approval (PET-64). Check the plan against Done cards every evening and move work between members the same day | Open |
| R9 | People outside the team are needed for the setup test (PET-53) and the feedback for the second change (PET-73) and may not be available before 24 December. The independent requirements review (PET-60) was done as a simulation on 17 December | Medium | High | Veli | Ask the instructor and another team on 18 December, both at once; agree dates no later than 22 and 23 December | Open |
| R10 | AI-assisted work is not recorded, or a member cannot explain work submitted under their name | Medium | High | Hasan | [AI assistance log](ai-assistance.md) (PET-77); AI use stated in every pull request ([rule](kanban-policies.md#ai-assistance)); each member walks through their own cards before the defense | Open |

## Checkpoint reviews

At each checkpoint:

1. Check the likelihood, impact, owner and mitigation of every open risk.
2. Add new risks with the next ID. Set risks that no longer apply to Closed; do not delete them.
3. Fill in the review date, who took part and what changed. Write "No changes" if nothing changed.

| Week | Review due | Reviewed on | Reviewed by | Changes |
| --- | --- | --- | --- | --- |
| 1 | 2026-12-04 | Not reviewed | | Missed. Found in the week 3 review |
| 2 | 2026-12-11 | Not reviewed | | Missed. Found in the week 3 review |
| 3 | 2026-12-18 | 2026-12-17, updated 2026-12-18 | Heval | R1, R4 and R5 more likely; R7 less likely; R2 closed; R3 and R4 mitigations linked to cards; R8 to R10 added; R4, R8 and R9 updated after the PET-25, PET-59 and PET-60 merges. See the [week 3 progress report](reports/2026-12-18-week-3-progress.md#risk-register-review) |
| 4 | 2026-12-25 | | | |
| 5 | 2026-12-30 | | | |
