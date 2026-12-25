# Second process improvement: merge on the day of approval

Jira card: PET-64

Data collected: 2026-12-24, from the GitHub pull request history. Times are Europe/Istanbul. Durations are calendar hours, including nights.

## Result

The action was to **merge a pull request on the day it is approved, once the pipeline is green**. It worked against its own target, but it did not make the typical merge faster.

- **The target was met.** After the action, every pull request was merged within 24 hours of its first approval (17 of 17, before 26 of 27), and 16 of 17 on the day of approval (before 24 of 27). The longest wait fell from 107.1 hours to 15.9 hours. No pull request was merged without an approval (before: 2).
- **The typical wait did not fall.** The median wait rose from 0.2 to 2.5 hours, and fewer pull requests were merged within 2 hours (8 of 17, before 18 of 27). Without the one 107-hour case, the "before" average is 3.0 hours, lower than the 4.2 hours after.
- **Conclusion:** the action removed the long waits (more than a day) that PET-30 found. It did not shorten the ordinary wait of a few hours, because merges were done in batches, late in the morning and late in the evening.

The after window is 5 days instead of a week, because the project ends on 24 December.

## 1. The problem

The [PET-30 analysis](bottleneck-analysis-in-review.md) found that after its action (request a reviewer, review within one day), the wait moved from review to merge: approval to merge averaged 16.4 hours in week 2, and PET-39 (#10) waited 107.1 hours after approval. Nobody was responsible for merging an approved pull request, and there was no time limit.

## 2. The action

Agreed on 17 December in the [flow report for the week of 7 December](reports/2026-12-07.md#improvement-actions), confirmed by Veli and Hasan in the team chat the same day, and measured from 19 December:

> The author merges on the day of approval, once the pipeline is green. If commits are added after the approval, the author asks for a new approval first. Measure: approval to merge under 24 h.

Owner: Hasan. Due: 23 December. The rule is part of the [Definition of Done](../kanban-policies.md#definition-of-done), item 7: "merged into `main` ... on the day it is approved".

## 3. Measurement

**Metric:** from the first approval by a member other than the author to the merge, as in PET-30 and the week 3 report. Approvals after the merge do not count.

- **Before:** pull requests merged from 7 to 18 December (#10 to #40, 27 pull requests). These are the weeks of the [week 2](reports/2026-12-07.md) and [week 3](reports/2026-12-14.md) reports.
- **After:** pull requests merged from 19 to 23 December (#41 to #57, 17 pull requests).
- **Left out:** #23 and #31 (before window), which were merged without an approval, so they have no approval-to-merge time. They are listed in the [review exceptions](../kanban-policies.md#exceptions).

| | Before (7–18 Dec) | After (19–23 Dec) |
| --- | --- | --- |
| Pull requests | 27 | 17 |
| Average | 6.8 h | 4.2 h |
| Average without #10 | 3.0 h | (no change) |
| Median | 0.2 h | 2.5 h |
| Longest | 107.1 h (#10) | 15.9 h (#50) |
| Within 2 h | 18 of 27 | 8 of 17 |
| **Within 24 h (the target)** | **26 of 27** | **17 of 17** |
| **On the day of approval** | **24 of 27** | **16 of 17** |
| Merged without an approval | 2 (#23, #31) | 0 |

By week, with the same definition:

| Window | Pull requests | Average | Median | Longest | Same day |
| --- | --- | --- | --- | --- | --- |
| Week 2 (7–13 Dec) | 8 | 16.5 h | 0.6 h | 107.1 h | 6 of 8 |
| Week 3 (14–18 Dec) | 19 | 2.8 h | 0.2 h | 20.9 h | 18 of 19 |
| 19–21 Dec | 10 | 4.5 h | 3.8 h | 11.4 h | 10 of 10 |
| 22–23 Dec | 7 | 3.9 h | 1.3 h | 15.9 h | 6 of 7 |

The [week 3 report](reports/2026-12-14.md#follow-up-on-the-pet-30-action) gave a baseline of 4.8 hours. That figure covered only #20 to #26, the pull requests merged before the report was written on 17 December, and the script reproduces it for those six. The full week, with the 13 pull requests merged on 17 and 18 December, averages 2.8 hours. The [PET-61 report](reports/2026-12-19.md#first-results-of-the-pet-64-action) compared its first results with the 4.8-hour figure; this page uses the full window, as the card asks.

### After the action, pull request by pull request

| Pull request | Card | First approval | Merged | Approval to merge |
| --- | --- | --- | --- | --- |
| [#42](https://github.com/hevalsogut/pet-adoption-site/pull/42) | PET-75 | 19 Dec 00:15 | 19 Dec 00:25 | 0.2 h |
| [#41](https://github.com/hevalsogut/pet-adoption-site/pull/41) | PET-71 | 19 Dec 00:29 | 19 Dec 11:21 | 10.9 h |
| [#43](https://github.com/hevalsogut/pet-adoption-site/pull/43) | PET-72 | 20 Dec 10:52 | 20 Dec 11:20 | 0.5 h |
| [#44](https://github.com/hevalsogut/pet-adoption-site/pull/44) | PET-76 | 20 Dec 00:12 | 20 Dec 11:35 | 11.4 h |
| [#46](https://github.com/hevalsogut/pet-adoption-site/pull/46) | PET-44 | 20 Dec 12:47 | 20 Dec 18:17 | 5.5 h |
| [#45](https://github.com/hevalsogut/pet-adoption-site/pull/45) | PET-26 | 20 Dec 12:28 | 20 Dec 18:32 | 6.1 h |
| [#47](https://github.com/hevalsogut/pet-adoption-site/pull/47) | PET-45 | 20 Dec 20:33 | 20 Dec 23:00 | 2.5 h |
| [#48](https://github.com/hevalsogut/pet-adoption-site/pull/48) | PET-68 | 21 Dec 19:15 | 21 Dec 19:18 | 0.0 h |
| [#49](https://github.com/hevalsogut/pet-adoption-site/pull/49) | PET-77 | 21 Dec 19:43 | 21 Dec 23:13 | 3.5 h |
| [#51](https://github.com/hevalsogut/pet-adoption-site/pull/51) | PET-63 | 21 Dec 19:46 | 21 Dec 23:51 | 4.1 h |
| [#50](https://github.com/hevalsogut/pet-adoption-site/pull/50) | PET-46 | 21 Dec 19:52 | 22 Dec 11:45 | 15.9 h |
| [#52](https://github.com/hevalsogut/pet-adoption-site/pull/52) | PET-74 | 22 Dec 09:50 | 22 Dec 11:45 | 1.9 h |
| [#53](https://github.com/hevalsogut/pet-adoption-site/pull/53) | PET-54 | 22 Dec 14:07 | 22 Dec 15:24 | 1.3 h |
| [#54](https://github.com/hevalsogut/pet-adoption-site/pull/54) | PET-73 | 22 Dec 15:22 | 22 Dec 15:46 | 0.4 h |
| [#55](https://github.com/hevalsogut/pet-adoption-site/pull/55) | PET-67 | 22 Dec 15:57 | 22 Dec 16:11 | 0.2 h |
| [#56](https://github.com/hevalsogut/pet-adoption-site/pull/56) | PET-66 | 22 Dec 16:31 | 22 Dec 23:48 | 7.3 h |
| [#57](https://github.com/hevalsogut/pet-adoption-site/pull/57) | PET-61 | 23 Dec 00:00 | 23 Dec 00:01 | 0.0 h |

**The one miss, #50 (PET-46):** Hasan approved at 19:52 on 21 December. Heval approved the same commit at 09:49 the next morning, and the pull request was merged at 11:45. No reason for the overnight wait is recorded.

## 4. Why the typical wait did not fall

- **Merges came in batches.** Of the 17 merges after the action, 5 were between 11:00 and 12:00 and 4 between 23:00 and 00:00. Approvals were spread over the day. A pull request approved in the afternoon was often merged in the late-evening batch: still the same day, so within the rule, but several hours later.
- **"Same day" allows hours of waiting.** An approval at 15:00 and a merge at 23:00 meets the rule. The rule targeted the waits of more than a day, and those are gone.
- **The work was different.** On 17 and 18 December many small documentation pull requests were approved and merged within minutes of each other, which pulls the "before" median down. After 19 December, three of the longer waits had a second approval before the merge: #44 (second approval 10:52, merged 11:35), #50 (09:49, merged 11:45) and #56 (Veli's approval after a further commit, merged 23:48).

The reasons for the individual waits are not recorded. This is our reading of the times.

## 5. Next step

For the final improvement discussion (PET-62):

- **Keep** the rule. It met its target, and there were no merges without an approval after it.
- **Consider** the stricter version that the card suggested: merge within 2 hours of approval once CI is green, or let the reviewer merge after approving. This targets the batching in section 4. It was not tried, so its effect is not known.

## Limits

- The after window is 5 days and 17 pull requests. One slow pull request changes the average by about 1 hour.
- The before window includes #10, approved on 5 December, before the window began. It is counted because it was merged in the window, as in PET-30.
- Approvals given while a pull request was still a draft (#25, #26, #50) are counted from the approval, so a draft that sat approved before leaving draft counts as waiting.
- The action was in place together with other changes (the Definition of Done from 18 December, the end-of-project rush), so the change cannot be explained by the action alone.

## How to repeat the measurement

1. List merged pull requests with their reviews: `gh pr list --state merged --limit 100 --json number,author,mergedAt,reviews`.
2. For each one, take the first `APPROVED` review by someone other than the author, submitted before `mergedAt`.
3. Group by merge date (Europe/Istanbul) and compare the tables above.
