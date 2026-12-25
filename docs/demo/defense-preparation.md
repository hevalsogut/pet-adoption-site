# Defense preparation

PET-55. Before the defense, each member must be able to explain their own area, the board metrics and one design decision ([risk R10](../risks.md)). This page collects the facts and where to find them.

> Drafted with Claude Code from the repository. It is a study aid, not proof that someone can explain the work. Each member corrects their own part and signs at the [end](#sign-off).

## 1. Areas

The cards come from the merged pull requests on GitHub. The design decisions are suggestions: each member can choose another one.

### Hasan: infrastructure, security, finalization and release

| | |
| --- | --- |
| Cards | Skeleton, CI and database (PET-14, 15, 16), Docker and release (PET-17, 18, 52), security (PET-39), application entity (PET-35), status history (PET-47), finalization (PET-43), CHG-1 record and CHG-3 (PET-25, 73), Definition of Done, architecture, AI log (PET-65, 75, 77), CI failure and fault injection (PET-76, 67), SC-03 and demo (PET-50, 55) |
| Decision | [D3](../architecture.md#d3-status-history-written-in-the-same-transaction): the status history is written in the same transaction as the change |
| In short | `StatusHistoryService` is the only way to change a status, and it refuses to run without the caller's transaction (`Propagation.MANDATORY`). So a change and its history entry are saved together or not at all. Database triggers do not know the actor and the reason. An event after the commit can be lost if the process stops. |
| Be ready for | Why did a failed deployment look successful ([D-04](../defects.md#d-04-a-failed-deployment-can-be-reported-as-deployed)), and why did it happen after a merge without a review? What does a rollback do to the database ([recovery guide](../recovery.md#4-flyway-migrations-and-data-compatibility))? |

### Heval: animals, competing applications, flow metrics and process

| | |
| --- | --- |
| Cards | Repository and policies (PET-13, 27), animals (PET-31, 32, 34), own applications and withdrawal (PET-38, 37), closing competing applications (PET-44), submission and review start (PET-36, 40: Veli opened the pull requests, the commits are Heval's), detailed specifications (PET-71), metrics and improvements (PET-28, 29, 30, 57, 58, 61, 64), risks, TDD log, defect log (PET-23, 66, 69) |
| Decision | [D1](../architecture.md#d1-pessimistic-row-locks-for-status-changes): row locks, and one lock order |
| In short | Every status change locks the row first (`SELECT ... FOR UPDATE`), so a second request waits and is checked against the real current state. Finalizing A also closes B, so two requests could wait for each other. That is why everything that locks more than one row locks the animal first and then the applications in id order. The price is short waits, and discipline in every new write path. |
| Be ready for | How do you know the lock order matters? (`FinalizationLockOrderConcurrencyTests` fails with the earlier order.) Why did the second improvement not lower the median wait? |

### Veli: requirements, decisions on applications, and concurrency safeguards

| | |
| --- | --- |
| Cards | Client meeting, requirements and SRS (PET-19, 20, 21, 24, 60, 70), UML models (PET-22, 74), browsing animals (PET-33), approve and reject (PET-41, 42), history endpoints (PET-48), home check (PET-72, 26), second finalization and optimistic locking (PET-45, 46), coverage (PET-49), acceptance scenarios (PET-68), final report (PET-54) |
| Decision | The safeguards beside the locks in [D1](../architecture.md#d1-pessimistic-row-locks-for-status-changes): a database constraint and a version column |
| In short | The constraint allows one Finalized application per animal, even if the code forgets a lock or someone uses SQL (V8). The version column stops an old edit of an animal from overwriting a newer change (V9). Neither replaces the locks: a constraint cannot express the allowed status changes, and a stale version is only found when the change is written. |
| Be ready for | How did CHG-1 change a rule that was already built, and which tests failed first ([evidence](../tdd/requirement-change-1.md))? Where is a refused finalization recorded? |

## 2. Board metrics, for everyone

| Period | Throughput (cards Done) | Average cycle time | Source |
| --- | --- | --- | --- |
| 30 Nov – 3 Dec | 5 | 1.3 days (3 of 5 cards) | [Week 1](../metrics/reports/2026-11-30.md) |
| 7 – 13 Dec | 8 | 1.8 days (42.7 h) | [Week 2](../metrics/reports/2026-12-07.md) |
| 14 – 17 Dec | 7 when the report was collected | 0.1 days (5.2 h) | [Week 3](../metrics/reports/2026-12-14.md) |
| 19 – 21 Dec | 10 | 0.4 days (9.0 h) | [19–21 December](../metrics/reports/2026-12-19.md) |
| From 22 Dec | Not reported yet | | PET-62 |

- **WIP:** the cards in a column now. The limits are 3 in In Progress and 2 in In Review. A blocked card counts.
- **Throughput:** the cards that entered Done in a period.
- **Cycle time:** from entering In Progress to entering Done.
- **Work item age:** how long an open card has been in work.

What the numbers led to:

1. **The bottleneck was In Review** ([PET-30](../metrics/bottleneck-analysis-in-review.md)). Action: ask for a reviewer at once and review within a day. Reviews came in time (7 of 8), but the time in In Review still rose from 10.3 to 30.2 hours, because the wait moved to the merge.
2. **Merge on the day of approval** ([PET-64](../metrics/second-improvement-merge-on-approval-day.md)). Merged within 24 hours: 26 of 27 before, 17 of 17 after. The longest wait fell from 107.1 to 15.9 hours, but the median rose from 0.2 to 2.5 hours.

Say the weak points yourself:

- Some cards were moved late, so short cycle times are partly a sign of late moves.
- The limits were broken: In Review twice on 9 and 10 December, In Progress once on 20 December. None was written on the card at the time.
- The week 3 progress report counts 14 cards for 14 to 17 December and the flow report 7, because the flow report was collected before the day was over.
- The periods differ in length, so compare the throughput with care.

## 3. Practice

1. Open two of your own pull requests and explain without notes: what changed, why, and which test would fail without it.
2. Show your decision in the code, name one alternative and say what it would cost.
3. Explain the four metrics and one improvement in two minutes.
4. Another member asks one question from "Be ready for".

## Sign-off

Fill in your own row after you have done the practice with another member.

| Member | Part presented | Practised with | Date |
| --- | --- | --- | --- |
| Hasan | | | |
| Heval | | | |
| Veli | | | |
