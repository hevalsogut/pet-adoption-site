# Bottleneck analysis: waiting in In Review

Jira card: PET-30

Data collected: 2026-12-13, from the Jira card history and the GitHub pull request history. Times are Europe/Istanbul. Durations are calendar hours, including nights and weekends.

## Result

The bottleneck is **In Review**. Our action was to request a reviewer when opening a pull request and to review within one day.

- **The action was followed:** a reviewer was requested on 8 of 8 pull requests, and 7 of 8 were approved within one day (before: 4 of 7).
- **The bottleneck is still there:** average time in In Review rose from 10.3 to 30.2 hours.
- **Part of the wait moved:** the longest wait is now between approval and merge, which the action did not cover.

## 1. The bottleneck

**Metric:** time in In Review, from the card's entry into In Review until its entry into Done.

In the [week 1 report](reports/2026-11-30.md), PET-16 waited 40.9 hours and PET-19 waited 30.1 hours. In Review reached its limit of 2 on 2 December, and no card reached Done that day. In Progress was much shorter for both cards (under 5 minutes on the board, although cards were often moved late).

## 2. Cause

| Pull request | Reviewer requested | Opened to first approval | Approval to merge |
| --- | --- | --- | --- |
| #5 (PET-16) | Never | 41.3 h | 0.1 h |
| #6 (PET-19) | At once | 30.7 h | 0.1 h |
| #7 (PET-20) | After 30.2 h | 30.6 h | 0.1 h |

Almost all of the wait was for the first approval. All three were approved within a few seconds of each other on 3 December, so reviews were done as a batch.

- Two of the three had no reviewer requested at the start, so nobody was responsible for the review.
- #6 had a reviewer at once and still waited. A request alone was not enough; there was also no agreed time limit.

## 3. Improvement action

Agreed in the week 1 report on 3 December: **request a reviewer when opening a pull request, and review within one day.** Owner: Hasan. Due: 11 December.

## 4. Effect

- **Before:** the 7 cards that entered In Review from 30 November to 3 December (PET-14, 15, 16, 19, 20, 23, 29; pull requests #3 to #9).
- **After:** the 8 cards that entered In Review from 5 to 10 December (PET-21, 22, 24, 31, 32, 33, 39, 49; pull requests #10 to #17).

### Same metric: time in In Review (Jira)

| | Before | After |
| --- | --- | --- |
| Cards | 7 | 8 |
| Average | 10.3 h | 30.2 h |
| Median | 0.2 h | 18.3 h |
| Longest | 40.9 h (PET-16) | 107.3 h (PET-39) |
| Cards over 24 h | 2 | 3 |
| Time over the WIP limit of 2 | 0 h | 18.3 h |

The limit was broken twice, with 3 cards in In Review each time: 9 December 21:58 to 22:13 (PET-24, 31, 39), and 9 December 22:24 to 10 December 16:26 (PET-24, 31, 32). Neither breach was noted on the cards, which our [policies](../kanban-policies.md#wip-limits) require.

### Where the time went (GitHub)

| | Before | After |
| --- | --- | --- |
| Reviewer requested within 30 minutes | 2 of 7 | 8 of 8 |
| First approval within 24 h | 4 of 7 | 7 of 8 |
| Opened to first approval, average | 15.1 h | 13.9 h |
| Approval to merge, average | 2.1 h | 16.4 h |
| Opened to merge, average | 17.2 h | 30.3 h |

For #13, which started as a draft, the time is counted from when it was marked ready for review.

### Cards over 24 hours after the action

| Card | In Review | Where it waited |
| --- | --- | --- |
| PET-39 (#10) | 107.3 h | Approved after 0.2 h, then 107.1 h until merge. The last commit was pushed about a minute after the latest approval, and its pipeline passed. No reason for the wait is recorded. |
| PET-49 (#17) | 68.7 h | Waited for the first approval, from Thursday to Sunday. This is the one review that missed the one-day target. |
| PET-24 (#13) | 28.7 h | Approved after 8.1 h, then 20.4 h until merge. |

The wait also caused rework. PET-31 was developed while PET-39 was still unmerged, and both added a `V2` migration. PET-31 had to renumber its migration to `V3` after PET-39 merged.

### Why the wait moved

Our policies say who may approve, but not who merges an approved pull request or by when. An approved card can therefore stay in In Review with nobody responsible for it. This is our reading of the data; the reasons for the individual delays are not recorded.

## 5. Next step

Keep the current action. For the next weekly meeting, we propose:

| Proposed action | Measure | Owner | Due |
| --- | --- | --- | --- |
| The author merges on the day of approval, once the pipeline is green. If commits are added after the approval, the author asks for a new approval first. | Approval to merge under 24 h for every pull request | To be agreed | To be agreed |
| Do not move a card into In Review when it already holds 2 cards. Review or merge one first. | 0 hours over the limit | To be agreed | To be agreed |

## Limits of this analysis

- The groups are small (7 and 8 cards), so one slow card changes the average a lot. Without PET-39, the "after" average is 19.2 h, which is still higher than before.
- The Jira "before" numbers are too low. PET-14 and PET-15 show 3 minutes in In Review, but their pull requests were open for 8.1 hours. PET-20 shows 1 minute, but its pull request was open for 30.7 hours. The GitHub numbers avoid this problem and also show a longer total wait after the action.
- The work was different in the two periods, so the change cannot be explained by the action alone.

## How to repeat the measurement

1. For each card, open **Activity → History** in Jira. Subtract the time it entered In Review from the time it entered Done.
2. For each pull request, note when it was opened (or marked ready for review), when a reviewer was requested, the first approval and the merge.
3. Compare the same tables for the next group of cards.
