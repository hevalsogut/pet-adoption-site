# Kanban policies

These rules match our Jira board (project `PET`). If the board and this file disagree, fix one of them.

## Work item

A work item is one user story or technical task that one member can finish in one to two days. Bigger work is split before it moves to Ready.

## Columns

| Column | Entry rule | Exit rule |
| --- | --- | --- |
| Backlog | Any idea or story, ordered by priority | Moves to Ready when it has acceptance criteria, is 1–2 days of work and its dependencies are resolved |
| Ready | Meets the Ready rule above | A member pulls it into In Progress when they have capacity (WIP limit respected) |
| In Progress | Pulled by one member; branch named `PET-<n>-short-name`. TDD happens here | Pull request opened, pipeline green (once CI exists), review requested |
| In Review | Pull request open and pipeline passed (once CI exists) | Another member (not the author) has approved; review comments resolved |
| Done | Pull request merged to `main`, pipeline passed (once CI exists), acceptance criteria met | Final |

Nobody pushes directly to `main`. See the working rules in the [README](../README.md#working-rules). They are enforced by review, not by GitHub.

## WIP limits

| Column | Limit |
| --- | --- |
| In Progress | 3 |
| In Review | 2 |

Every breach is noted on the card and discussed in the weekly improvement meeting.

## Pull rule

- Finish or unblock work on the right side of the board before pulling new work.
- Review requests come before new work.
- Pull the top card from Ready. Nobody pushes work onto another member.

## Blocked

- Add the Jira flag and a comment that says what blocks the card and who can unblock it.
- A blocked card stays in its column and counts against the WIP limit.
- Remove the flag when the block is gone.

## Metrics

- **Cycle time:** from entry into In Progress until entry into Done.
- **Work item age:** days since entry into In Progress, for open cards.

## Routines

- **Daily:** each member checks that the board matches reality. Moving your card is part of being done.
- **Weekly:** metrics report and an improvement meeting with written actions and owners.
