# Evidence archive

Course guide, section 15: "Keep a downloadable export or archive of essential evidence in case a hosted account later becomes unavailable." Section 6 also asks for a usable export with links, identifiers and history when a service cannot be shared directly. Added for PET-78.

The repository already holds the documents, the code and its history. The archive adds the evidence that lives only on GitHub and Jira.

## What the archive contains

| File | Content |
| --- | --- |
| `github/pull-requests.json` | Every pull request: number, title, author, branch, head commit, created, merged and closed times, merge commit |
| `github/reviews.json` | Every review: pull request, reviewer, state (approved or changes requested), reviewed commit, time and comment |
| `github/ci-runs.json` | Every GitHub Actions run: workflow, branch, commit, event, result, times and link |
| `github/tags.json`, `github/releases.json` | Tags with their commits, and releases |
| `github/main-history.tsv` | Commit history of `origin/main` (or `EXPORT_REF`) with author names (no email addresses) |
| `jira/issues.json` | Every PET card with its complete changelog (status and field changes), all comments, assignee, parent and dates. Email addresses and avatar links are removed. |
| `jira/completeness.tsv` | For each card: changelog entries and comments exported, against the totals Jira reports |
| `SUMMARY.txt` | Counts, and the revision the export was taken from |

## When and how

It is run **once after the `v1.0.0` release** (PET-54), from an up-to-date `main`, so the archive includes the release run. The `.tar.gz` file is attached to the GitHub release `v1.0.0` and submitted with the final report. It is not committed: the `evidence-archive/` folder is in `.gitignore`.

```sh
git checkout main && git pull
export JIRA_EMAIL=...            # your Atlassian login
export JIRA_API_TOKEN=...        # https://id.atlassian.com/manage-profile/security/api-tokens
scripts/export-evidence.sh       # writes evidence-archive/evidence-<time>/ and the .tar.gz
gh release upload v1.0.0 evidence-archive/evidence-*.tar.gz
```

Requirements: `gh` signed in with read access, `jq` and `curl`. Without `JIRA_EMAIL` and `JIRA_API_TOKEN`, the GitHub part still runs and the Jira part is skipped.

**Jira without a token:** in Jira, open *Filters → View all work items*, search `project = PET ORDER BY key`, and choose *Export → Export Excel CSV (all fields)*. The CSV has the current fields and comments but not the full status history. That history is also in the flow reports (`docs/metrics/reports/`).

## Completeness and privacy checks

The script stops with an error, and creates no archive, in these cases:

- **Incomplete Jira history.** The changelog and the comments of every card are read page by page from their own endpoints (`/issue/{key}/changelog` and `/issue/{key}/comment`), not taken from the search result, which can cut them short. For each card the number exported must equal the total Jira reports. The counts are kept in `jira/completeness.tsv`.
- **Personal data or credentials.** Every exported file is checked, both GitHub and Jira, including review bodies and comments copied word for word. Email addresses are first replaced with `[email removed]`. Then the whole export is scanned for email addresses, token formats (GitHub, Atlassian, Slack, AWS), private keys, bearer headers, and password assignments other than the synthetic development values in the README (`petadoption`, `applicant`, `staff`, `manager`). Any match stops the script with exit code 1. A finding is reported only as `file:line` and a rule name (`email`, `credential` or `password`), never with the matched text, so the check itself does not leak what it found.
- **Scan errors.** A missing or unreadable folder, a file that cannot be read or redacted, or a `grep` error stops the script with exit code 2. Only `grep`'s "no match" result counts as clean. This also applies to the filter that drops the documented synthetic passwords: if it fails, the script stops with exit code 2 instead of treating the scan as clean.

The regression checks for these rules are in [`scripts/test-export-evidence.sh`](../scripts/test-export-evidence.sh). The script plants synthetic values in a temporary folder and runs seven cases: clean data, a token, a password, an email address, a missing folder, an unreadable file, and an error in the exclusion filter (simulated with a stand-in `grep`). It checks the exit code of each case and that no planted value appears in the output. Run it after any change to the export script.

After redacting a match by hand, check the folder again before packaging it:

```sh
scripts/export-evidence.sh --check-only evidence-archive/evidence-<time>
tar -czf evidence-archive/evidence-<time>.tar.gz -C evidence-archive evidence-<time>
```

Before sharing, also open `SUMMARY.txt` and check that the counts and the revision are what you expect.

## Archive for v1.0.0

Created on 26 December 2026 at 00:06 Istanbul time (`evidence-2026-12-25T210600Z`), after the `v1.0.0` release, with the full script (GitHub and Jira). It is attached to the release:

- **Archive:** [evidence-2026-12-25T210600Z.tar.gz](https://github.com/hevalsogut/pet-adoption-site/releases/download/v1.0.0/evidence-2026-12-25T210600Z.tar.gz) (163,503 bytes)
- **SHA-256:** `e0a6343275fda07162804cc308af819cd39216ebfa248aaeb4a3a6a938a9bbe6`
- **Contents:** 67 pull requests, 106 reviews, 181 CI runs, tags `v0.1.0`, `v1.0.0-rc1` and `v1.0.0`, and the commit history of `main` at `5d1c10f` (the `v1.0.0` revision). From Jira: 75 cards (PET-4 to PET-78), 613 changelog entries and 74 comments. Every card's changelog and comment count equals Jira's total (`jira/completeness.tsv`).
- **Privacy check:** passed. No email addresses or credential patterns were found, and no `emailAddress` field is left in the Jira export.

How the result was checked:

- **A card with long history, compared with Jira directly:** PET-31 has 16 changelog entries in the archive, and Jira's changelog API also reports 16, with the same timestamps. PET-62 has 4 comments, and Jira also reports 4.
- **Against the flow-report dataset:** all 303 status changes of PET-13 to PET-77 used for the [final flow report](metrics/reports/2026-12-22.md) are in the archive. The archive also has later moves from 25 December, and the moves made when cards were created.
- **Fail-closed check:** tested with synthetic data after Veli's second review. Clean data (`DB_PASSWORD=petadoption`, `password: applicant`) passed with exit code 0. A `ghp_…` token and `password=hunter2secret` gave exit code 1 and were reported only as `a.json:2 credential` and `a.json:3 password`. An email address in a `.txt` file was reported as `n.txt:1 email`. Neither the token, the password nor the email address appeared in the output. A missing folder and an unreadable file gave exit code 2. The `v1.0.0` archive was checked again with the new version and passed.

The archive was made before PET-78 itself was merged, so PET-78's last moves are not in it. If the team wants a final snapshot, run the script again after the last card is Done and attach the new archive next to this one.
