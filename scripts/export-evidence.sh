#!/usr/bin/env bash
# PET-78: exports the process evidence that lives outside the repository (GitHub pull requests,
# reviews, CI runs, tags and releases; Jira cards with their history and comments) into a dated
# folder and a .tar.gz archive, so the evidence survives if a hosted account becomes unavailable
# (course guide, section 15).
#
# Usage: scripts/export-evidence.sh [output-dir]          default: ./evidence-archive
# Needs: gh (signed in with read access to the repository), jq, curl.
# Jira part (optional): set JIRA_EMAIL and JIRA_API_TOKEN (an Atlassian API token) in the shell.
# Without them the Jira part is skipped and the script says so. Never write the token to a file.
#
# Email addresses and avatar links are removed from the Jira export. The GitHub export contains
# only logins, which are already public on the pull requests.
set -euo pipefail

REPO="hevalsogut/pet-adoption-site"
JIRA_SITE="https://hevalsogut.atlassian.net"
JIRA_PROJECT="PET"

cd "$(dirname "$0")/.."
stamp="$(date -u +%Y-%m-%dT%H%M%SZ)"
out="${1:-evidence-archive}/evidence-${stamp}"
mkdir -p "$out/github" "$out/jira"

echo "Exporting GitHub evidence for ${REPO} to ${out}/github"
gh api --paginate "repos/${REPO}/pulls?state=all&per_page=100" \
	--jq '.[] | {number, title, user: .user.login, state, draft, created_at, closed_at, merged_at,
		merge_commit_sha, head: .head.ref, head_sha: .head.sha, base: .base.ref, html_url}' \
	| jq -s 'sort_by(.number)' > "$out/github/pull-requests.json"

jq -r '.[].number' "$out/github/pull-requests.json" | while read -r n; do
	gh api --paginate "repos/${REPO}/pulls/${n}/reviews?per_page=100" \
		--jq ".[] | {pull_request: ${n}, user: .user.login, state, commit_id, submitted_at, body, html_url}"
done | jq -s '.' > "$out/github/reviews.json"

gh api --paginate "repos/${REPO}/actions/runs?per_page=100" \
	--jq '.workflow_runs[] | {id, name, event, head_branch, head_sha, status, conclusion,
		created_at, updated_at, run_attempt, html_url}' \
	| jq -s 'sort_by(.created_at)' > "$out/github/ci-runs.json"

gh api --paginate "repos/${REPO}/tags?per_page=100" --jq '.[] | {name, sha: .commit.sha}' \
	| jq -s '.' > "$out/github/tags.json"
gh api --paginate "repos/${REPO}/releases?per_page=100" \
	--jq '.[] | {tag_name, name, draft, prerelease, created_at, published_at, html_url}' \
	| jq -s '.' > "$out/github/releases.json"
git log --format='%H%x09%an%x09%aI%x09%s' > "$out/github/main-history.tsv"

if [[ -n "${JIRA_EMAIL:-}" && -n "${JIRA_API_TOKEN:-}" ]]; then
	echo "Exporting Jira project ${JIRA_PROJECT} to ${out}/jira"
	token="" page=0
	while :; do
		page=$((page + 1))
		url="${JIRA_SITE}/rest/api/3/search/jql?jql=project%3D${JIRA_PROJECT}%20ORDER%20BY%20key&maxResults=100"
		url+="&fields=summary,status,issuetype,assignee,reporter,parent,labels,created,updated,resolutiondate,duedate,description,comment"
		url+="&expand=changelog"
		[[ -n "$token" ]] && url+="&nextPageToken=${token}"
		curl -fsS -u "${JIRA_EMAIL}:${JIRA_API_TOKEN}" -H 'Accept: application/json' "$url" \
			| jq 'walk(if type == "object" then del(.emailAddress, .avatarUrls, .self) else . end)' \
			> "$out/jira/issues-page-${page}.json"
		token="$(jq -r '.nextPageToken // empty' "$out/jira/issues-page-${page}.json")"
		[[ -z "$token" ]] && break
	done
	jq -s '[.[].issues[]]' "$out"/jira/issues-page-*.json > "$out/jira/issues.json"
	rm "$out"/jira/issues-page-*.json
	if grep -qE '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[a-z]{2,}' "$out/jira/issues.json"; then
		echo "Warning: the Jira export still contains text that looks like an email address. Check it before sharing." >&2
	fi
else
	echo "JIRA_EMAIL or JIRA_API_TOKEN not set: Jira export skipped. Use Jira's own export instead (see docs/evidence-archive.md)."
fi

{
	echo "Evidence export created ${stamp} from $(git rev-parse HEAD)"
	echo "Pull requests: $(jq length "$out/github/pull-requests.json")"
	echo "Reviews: $(jq length "$out/github/reviews.json")"
	echo "CI runs: $(jq length "$out/github/ci-runs.json")"
	echo "Tags: $(jq -r 'map(.name) | join(", ")' "$out/github/tags.json")"
	[[ -f "$out/jira/issues.json" ]] && echo "Jira cards: $(jq length "$out/jira/issues.json")"
} | tee "$out/SUMMARY.txt"

tar -czf "${out}.tar.gz" -C "$(dirname "$out")" "$(basename "$out")"
echo "Archive: ${out}.tar.gz"
