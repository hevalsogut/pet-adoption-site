# Flow metrics

How we collect flow metrics from our Jira board (project `PET`, team-managed Kanban board).

Board columns: Backlog, Ready, In Progress, In Review, Done.
WIP limits: In Progress 3, In Review 2. See [../kanban-policies.md](../kanban-policies.md).

## When

Every week, before the weekly improvement meeting. One member collects the numbers and fills in [weekly-report-template.md](weekly-report-template.md). The report is saved as `docs/metrics/reports/YYYY-MM-DD.md` (the Monday of that week) and merged through a pull request like any other change.

## Analyses

- [Waiting in In Review](bottleneck-analysis-in-review.md): bottleneck, improvement action and measured effect (PET-30)
- [Merge on the day of approval](second-improvement-merge-on-approval-day.md): second improvement, before 7–18 December and after 19–23 December (PET-64)
- [Final flow report and whole-project summary](reports/2026-12-22.md): 22–24 December, and 28 November to 24 December (PET-62)

## Metrics

Run the queries in Jira: **Filters → Advanced issue search**, switch to JQL.

### WIP (work in progress)

Number of cards currently in In Progress and In Review.

- On the board: each column header shows its card count and its limit. Jira marks a column that is over its limit.
- JQL:

  ```
  project = PET AND status = "In Progress"
  project = PET AND status = "In Review"
  ```

Write down the count for each column. If a column was over its limit at any time in the week, record it under WIP limit breaches. Breaches are also noted on the card (see the Kanban policies).

### Throughput

Number of cards that entered Done in the week.

```
project = PET AND issuetype != Epic AND status CHANGED TO "Done" DURING ("YYYY-MM-DD", "YYYY-MM-DD")
```

Use the Monday and Sunday of the week. The result count is the throughput. Epics are not work items: they group cards and were closed on 25 December when all their cards were Done (PET-78), so they are left out.

### Cycle time

**Definition:** time from a card's entry into In Progress until its entry into Done, in calendar days.

For each card in the throughput list:

1. Open the card and go to **Activity → History**.
2. Find the first change of Status to In Progress. That is the start.
3. Find the last change of Status to Done. That is the end.
4. Cycle time = end date − start date, in days.

Record each card's cycle time. Report the average and the longest for the week.

### Work item age

For cards that are not Done yet: days since the card entered In Progress.

```
project = PET AND status in ("In Progress", "In Review")
```

For each result, open **Activity → History**, find the first change of Status to In Progress, and count the days until today. Old cards are a signal to swarm on them or split them.

## Board reports

Reports must be turned on once: **Project settings → Features → Reports**.

### Cumulative flow diagram

1. Open the project and select **Reports** in the sidebar.
2. Select **Cumulative flow diagram**.
3. Set the date range to the week (or the whole project for trends).

A band that keeps getting wider shows a bottleneck in that column. Note it under bottlenecks seen.

### Cycle time chart

1. Open **Reports** and select the cycle time report.
2. Check what it measures. The cycle time chart on Jira boards can measure from first commit to deployment, which needs GitHub connected to Jira. That is not our definition.

If the board chart does not measure In Progress to Done, use the method in [Cycle time](#cycle-time) above as the source of truth. In that case, use the chart only as a visual, and say so in the report.

## Rules

- Use only numbers taken from Jira. If a number is missing, write "not collected" and the reason.
- Use the same queries every week so weeks can be compared.
