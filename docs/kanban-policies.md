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
| Done | The card meets the [Definition of Done](#definition-of-done) (code complete) | Final |

**In Review is for open pull requests only** (PET-62, 25 December). When a card's pull request is merged and work remains on the card, for example the release tag, the card goes back to In Progress until its next pull request is opened.

Nobody pushes directly to `main`. See the working rules in the [README](../README.md#working-rules). They are enforced by review, not by GitHub.

## Definition of Done

PET-65. The course guide (section 11) asks for an agreed Definition of Done. It has two levels: a card is **code complete** when it can move to Done, and a version is **release ready** when it can be tagged and shown to the client.

### Code complete (card → Done)

A card moves to Done only when all of these are true:

1. **Acceptance criteria met.** Every criterion on the Jira card is met, and the pull request lists each one with the test, file or check that shows it.
2. **Relevant tests pass.** New or changed behaviour has automated tests. For code cards, the failing test is committed and run before the implementation (TDD), and the red and green output is saved in `docs/tdd-evidence/`. Documentation-only cards need no tests, but their links and IDs are checked.
3. **Reviewed by another member.** At least one member other than the author approved the pull request, on its last commit, and no review still requests changes. If a commit is pushed after the approval, the author asks for a new approval before merging.
4. **CI green.** The `Build and test` check passed on the last commit of the pull request, and the CI run on `main` after the merge passed as well. A red `main` is fixed before any new card is pulled.
5. **Documentation updated.** The README API table, the SRS traceability, the models or `docs/deployment.md` are updated when the change affects them.
6. **No unresolved critical defect.** A critical defect breaks a Must requirement, loses or corrupts data, shows an applicant another person's data, or breaks the build or a deployment. Every defect is tracked in Jira and recorded in the defect log (PET-69). A card does not move to Done while a critical defect in the work it changes is unresolved. A separate card for the defect is not enough: the defect must be fixed first.
7. **Merged by the rules.** The pull request is merged into `main` through GitHub, in the order of the Jira "Depends on" links, on the day it is approved. The person who merges first checks items 3 and 4 on the pull request page.

### Release ready (version → tag)

The release workflow runs only after a tag is pushed, so a final tag cannot be checked before it exists. Readiness is therefore checked on a release candidate first, and the final release counts as published only after its own run passes.

Before the final tag is pushed:

1. Every card in the version is code complete, and `main` is green.
2. A release candidate (`v1.0.0-rc1`, PET-52) was built from the same `main` code. Its release run passed: the tests, the test deployment with Docker Compose and the smoke test on `/actuator/health` (see [deployment](deployment.md)).
3. The non-functional checks planned for the version (SRS NFR-01 to NFR-04) were run on the release candidate and their results recorded (PET-51).
4. The rollback to the previous version was rehearsed with the release candidate (PET-52).
5. There is no unresolved critical defect, and the release notes list the cards, the requirement IDs and any known defects.

After the final tag is pushed, the release is published only when the release run for that tag passed: CI, the test deployment and the smoke test. If the run fails, the version is not published. The fix goes on `main`, and the next patch version is tagged.

### Deployment policy

- Only a version tag `vX.Y.Z`, or `vX.Y.Z-rcN` for a release candidate, on a commit of `main` is released. The release workflow builds and tests it, deploys it to the test environment and runs the smoke test. The image is published only after the smoke test passes.
- A failed deployment rolls back to the previous version. This includes a version that Compose cannot start (D-04, fixed in PET-52; see the review of #23 below). A tag is never moved or reused; a broken release is fixed on `main` and released as the next patch version.
- The test environment holds synthetic data only. There is no production environment in this course project.
- The release candidate is tagged `v1.0.0-rc1` (PET-52). The final release `v1.0.0` (PET-54) must be release ready.

### Agreement and changes

All three members agree to this Definition of Done. The agreement is recorded as the approvals of the pull request that added it ([#39](https://github.com/hevalsogut/pet-adoption-site/pull/39), PET-65): Heval and Veli approve it, and Hasan is its author. It applies to cards that move to Done from the day #39 is merged. Cards that were Done earlier are not re-checked against it; for example, many of them have no saved red and green output (item 2).

Every later change to the Definition of Done is made through a pull request and recorded here with the date and the reason.

| Date | Card | Change | Reason |
| --- | --- | --- | --- |
| Merge of [#39](https://github.com/hevalsogut/pet-adoption-site/pull/39) | PET-65 | First version | Required by the course guide. The Done column rule alone did not cover review, documentation and defects, and two pull requests had been merged without an approval. Revised in review: critical defects block Done, and release readiness is checked on the release candidate before the final tag. |
| 25 December 2026 | PET-52 | Deployment policy: candidate tags `vX.Y.Z-rcN` are accepted, and the note about the open rollback defect is removed | The release workflow and `deploy-test.sh` were changed |

### Exceptions

A pull request that did not meet the review rule is recorded here, with its follow-up. The check is: an approval by another member, on the merged commit, before the merge. All merged pull requests up to #38 were checked on 18 December 2026; three did not meet it.

| Pull request | What happened | Follow-up |
| --- | --- | --- |
| [#23](https://github.com/hevalsogut/pet-adoption-site/pull/23) (PET-18, release workflow) | Merged by its author on 14 December, 20 minutes after it was opened, with no review. CI and the release rehearsal had passed. | Retrospective review by Veli on 18 December ([review](https://github.com/hevalsogut/pet-adoption-site/pull/23#pullrequestreview-6417399817)): see below. |
| [#31](https://github.com/hevalsogut/pet-adoption-site/pull/31) (PET-25, CHG-1) | Merged by its author on 17 December, four minutes after Veli requested changes, with no approval. | The requested changes were made in [#33](https://github.com/hevalsogut/pet-adoption-site/pull/33), which Veli approved before it was merged. The pre-merge check in item 7 was added because of this case. |
| [#10](https://github.com/hevalsogut/pet-adoption-site/pull/10) (PET-39, security) | Heval approved on 5 December. A later commit the same morning moved the users into the `app_user` table (V2 migration). The pull request was merged on 9 December without a new approval of that commit. | The merge came before the rule that a commit after an approval needs a new approval, which was agreed on 17 December ([flow report for the week of 7 December](metrics/reports/2026-12-07.md)). Veli reviewed commit `34a3681` on 18 December in the PET-65 review ([#39](https://github.com/hevalsogut/pet-adoption-site/pull/39)). The account lookup, the stored BCrypt hashes and the role mapping match the documented synthetic test setup, and CI passed for that commit. No follow-up is needed. |

**Retrospective review of #23** (Veli, 18 December). The tag and branch checks, the release rehearsal, the Compose deployment, the smoke test, the rollback and the deployment notes were checked, and the historical CI and rehearsal runs had passed. One defect was found in `scripts/deploy-test.sh`, which was still on `main` then. The script calls `deploy` as an `if` condition, and Bash ignores `set -e` there. So if `docker compose up` fails, the script still runs the smoke test. If the old version is still answering on the health endpoint, the script reports the new version as deployed and skips the rollback. This breaks a deployment, so it is a critical defect under item 6. Follow-up, done on 25 December: PET-52 adds an explicit failure check before the smoke test, plus a regression test for a failed Compose start. The rollback rehearsal needs both.

## AI assistance

PET-77. Every pull request says whether generative AI was used: the tool, the purpose, and how its output was checked. If it was used, the author adds a row to the [AI assistance log](ai-assistance.md) in the same pull request, and the reviewer checks both. The member who submits AI-assisted work must be able to explain it without the tool. This applies from the merge of the pull request that adds the log.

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
- A card that other cards depend on is pulled first. If it has not started on its planned day, the waiting cards are flagged with the card they wait on, and the team swarms on it that day (PET-62, 25 December).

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
