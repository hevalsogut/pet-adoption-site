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
- **Personal data or credentials.** Every exported file is checked, both GitHub and Jira, including review bodies and comments copied word for word. Email addresses are first replaced with `[email removed]`. Then the whole export is scanned for email addresses, token formats (GitHub, Atlassian, Slack, AWS), private keys, bearer headers, and password assignments other than the synthetic development values in the README (`petadoption`, `applicant`, `staff`, `manager`). Any match is listed and the script stops.

After redacting a match by hand, check the folder again before packaging it:

```sh
scripts/export-evidence.sh --check-only evidence-archive/evidence-<time>
tar -czf evidence-archive/evidence-<time>.tar.gz -C evidence-archive evidence-<time>
```

Before sharing, also open `SUMMARY.txt` and check that the counts and the revision are what you expect.

## Test run

The GitHub part was run on 25 December 2026 from `main` at `f0c9c35`: 66 pull requests, 102 reviews, 169 CI runs and the tags `v0.1.0` and `v1.0.0-rc1`. The Jira part has not been run yet, because it needs the API token of a team member.
