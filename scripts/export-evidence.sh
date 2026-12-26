#!/usr/bin/env bash
# PET-78: exports the process evidence that lives outside the repository (GitHub pull requests,
# reviews, CI runs, tags and releases; Jira cards with their full history and comments) into a dated
# folder and a .tar.gz archive, so the evidence survives if a hosted account becomes unavailable
# (course guide, section 15).
#
# Usage: scripts/export-evidence.sh [output-dir]          default: ./evidence-archive
#        scripts/export-evidence.sh --check-only <folder>  re-run the privacy check on an export
# Needs: gh (signed in with read access to the repository), jq, curl.
# Commit history is taken from origin/main; set EXPORT_REF to use another ref, for example v1.0.0.
# Jira part: set JIRA_EMAIL and JIRA_API_TOKEN (an Atlassian API token) in the shell. Without them
# the Jira part is skipped and the script says so. The token is never written to a file.
#
# Completeness: every Jira changelog and comment list is fetched page by page from its own endpoint
# and its count is compared with the total Jira reports. A mismatch stops the script.
# Privacy (fail-closed): email addresses are replaced with [email removed] in every exported file,
# then the whole export is scanned for email addresses and credential patterns. If anything is
# found, the script lists it and stops before creating the archive.
set -euo pipefail

REPO="hevalsogut/pet-adoption-site"
JIRA_SITE="https://hevalsogut.atlassian.net"
JIRA_PROJECT="PET"
EMAIL_RE='[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}'
# Token formats (GitHub, Atlassian, Slack, AWS), private keys, bearer headers, and password
# assignments other than the synthetic development values documented in the README.
SECRET_RE='gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|ATATT[A-Za-z0-9_=-]{20,}|xox[abpr]-[A-Za-z0-9-]{10,}|AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----|[Bb]earer [A-Za-z0-9._-]{20,}'
PASSWORD_RE='(password|passwd|pwd)["'"'"' ]*[:=][ "'"'"']*[^ "'"'"',;}]+'
SYNTHETIC_PASSWORDS='petadoption|applicant|staff|manager|\.\.\.|\$\{?[A-Z_]+\}?|<[^>]*>'

cd "$(dirname "$0")/.."
# Privacy, fail-closed. 1) Replace email addresses in every exported file. 2) Scan every file and
# stop on any email address or credential pattern that is left. Findings are reported only as
# file:line and a rule name, never with the matched text. Any scan error (missing or unreadable
# folder or file) stops the script with exit code 2; only grep's "no match" (exit 1) counts as clean.
scan_rule() { # scan_rule <rule-name> <grep-flags> <regex> [exclude-regex]; prints "file:line rule".
	local rule="$1" flags="$2" re="$3" exclude="${4:-}" raw status=0
	raw="$(grep -r -n -I -s -E $flags -- "$re" "$SCAN_DIR")" || status=$?
	if [[ "$status" -gt 1 ]]; then
		echo "Privacy check ERROR: the ${rule} scan of ${SCAN_DIR} failed (grep exit ${status})." >&2
		exit 2
	fi
	[[ -z "$raw" ]] && return 0
	if [[ -n "$exclude" ]]; then
		status=0
		raw="$(printf '%s\n' "$raw" | grep -viE -- "$exclude")" || status=$?
		if [[ "$status" -gt 1 ]]; then
			echo "Privacy check ERROR: the ${rule} exclusion filter failed (grep exit ${status})." >&2
			exit 2
		fi
		# status 1: every match was a documented synthetic value, so raw is empty.
	fi
	[[ -z "$raw" ]] && return 0
	printf '%s\n' "$raw" | cut -d: -f1,2 | sort -u | sed "s/\$/ ${rule}/"
}

privacy_check() {
	SCAN_DIR="$1"
	local findings
	if [[ ! -d "$SCAN_DIR" || ! -r "$SCAN_DIR" || ! -x "$SCAN_DIR" ]]; then
		echo "Privacy check ERROR: ${SCAN_DIR} is not a readable folder." >&2
		exit 2
	fi
	local f
	while IFS= read -r -d '' f; do
		if [[ ! -r "$f" || ! -w "$f" ]]; then
			echo "Privacy check ERROR: ${f} cannot be read or written." >&2
			exit 2
		fi
		if [[ "$f" == *.json || "$f" == *.tsv ]]; then
			if ! sed -E -i.bak "s/${EMAIL_RE}/[email removed]/g" "$f" 2>/dev/null; then
				echo "Privacy check ERROR: could not redact ${f}." >&2
				exit 2
			fi
			rm "${f}.bak"
		fi
	done < <(find "$SCAN_DIR" -type f -print0)
	findings="$(
		scan_rule email "" "$EMAIL_RE"
		scan_rule credential "" "$SECRET_RE"
		scan_rule password "-o -i" "$PASSWORD_RE" "[:=][ \"']*(${SYNTHETIC_PASSWORDS})[ \"',;}]*$"
	)"
	if [[ -n "$findings" ]]; then
		echo "Privacy check FAILED in ${SCAN_DIR}: possible email addresses or credentials. No archive was created." >&2
		echo "Findings (file:line rule; matched text is not shown):" >&2
		printf '%s\n' "$findings" >&2
		echo "Redact them, then check again with: scripts/export-evidence.sh --check-only ${SCAN_DIR}" >&2
		exit 1
	fi
	echo "Privacy check passed for ${SCAN_DIR}"
}

if [[ "${1:-}" == "--check-only" ]]; then
	privacy_check "${2:?Usage: scripts/export-evidence.sh --check-only <export-folder>}"
	exit 0
fi

stamp="$(date -u +%Y-%m-%dT%H%M%SZ)"
out="${1:-evidence-archive}/evidence-${stamp}"
mkdir -p "$out/github" "$out/jira"

jira_get() { # GET a Jira REST path; prints the JSON body.
	curl -fsS -u "${JIRA_EMAIL}:${JIRA_API_TOKEN}" -H 'Accept: application/json' "${JIRA_SITE}$1"
}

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
ref="${EXPORT_REF:-origin/main}"
git fetch -q origin
git log --format='%H%x09%an%x09%aI%x09%s' "$ref" > "$out/github/main-history.tsv"

if [[ -n "${JIRA_EMAIL:-}" && -n "${JIRA_API_TOKEN:-}" ]]; then
	echo "Exporting Jira project ${JIRA_PROJECT} to ${out}/jira"
	tmp="$out/jira/tmp"
	mkdir -p "$tmp"
	fields="summary,status,issuetype,assignee,reporter,parent,labels,created,updated,resolutiondate,duedate,description"
	token="" page=0
	while :; do
		page=$((page + 1))
		path="/rest/api/3/search/jql?jql=project%3D${JIRA_PROJECT}%20ORDER%20BY%20key&maxResults=100&fields=${fields}"
		[[ -n "$token" ]] && path+="&nextPageToken=${token}"
		jira_get "$path" > "$tmp/search-${page}.json"
		token="$(jq -r '.nextPageToken // empty' "$tmp/search-${page}.json")"
		[[ -z "$token" ]] && break
	done
	jq -s '[.[].issues[]]' "$tmp"/search-*.json > "$tmp/issues.json"

	: > "$tmp/issues.ndjson"
	: > "$tmp/counts.tsv"
	for key in $(jq -r '.[].key' "$tmp/issues.json"); do
		# Changelog: page through /changelog until isLast.
		start=0; : > "$tmp/cl.ndjson"
		while :; do
			jira_get "/rest/api/3/issue/${key}/changelog?startAt=${start}&maxResults=100" > "$tmp/page.json"
			jq -c '.values[]' "$tmp/page.json" >> "$tmp/cl.ndjson"
			cl_total="$(jq '.total' "$tmp/page.json")"
			got="$(jq '.values | length' "$tmp/page.json")"
			start=$((start + got))
			[[ "$(jq '.isLast // false' "$tmp/page.json")" == "true" || "$got" -eq 0 || "$start" -ge "$cl_total" ]] && break
		done
		# Comments: page through /comment until all of total are read.
		start=0; : > "$tmp/cm.ndjson"
		while :; do
			jira_get "/rest/api/3/issue/${key}/comment?startAt=${start}&maxResults=100" > "$tmp/page.json"
			jq -c '.comments[]' "$tmp/page.json" >> "$tmp/cm.ndjson"
			cm_total="$(jq '.total' "$tmp/page.json")"
			got="$(jq '.comments | length' "$tmp/page.json")"
			start=$((start + got))
			[[ "$got" -eq 0 || "$start" -ge "$cm_total" ]] && break
		done
		cl_got="$(wc -l < "$tmp/cl.ndjson" | tr -d ' ')"
		cm_got="$(wc -l < "$tmp/cm.ndjson" | tr -d ' ')"
		printf '%s\t%s\t%s\t%s\t%s\n' "$key" "$cl_got" "$cl_total" "$cm_got" "$cm_total" >> "$tmp/counts.tsv"
		if [[ "$cl_got" -ne "$cl_total" || "$cm_got" -ne "$cm_total" ]]; then
			echo "Incomplete Jira export for ${key}: changelog ${cl_got}/${cl_total}, comments ${cm_got}/${cm_total}" >&2
			exit 1
		fi
		jq -c --arg key "$key" --slurpfile cl "$tmp/cl.ndjson" --slurpfile cm "$tmp/cm.ndjson" \
			'.[] | select(.key == $key) | . + {changelog: $cl, comments: $cm}' "$tmp/issues.json" \
			>> "$tmp/issues.ndjson"
	done
	jq -s 'walk(if type == "object" then del(.emailAddress, .avatarUrls, .self) else . end)' \
		"$tmp/issues.ndjson" > "$out/jira/issues.json"
	{ printf 'key\tchangelog_exported\tchangelog_total\tcomments_exported\tcomments_total\n'; cat "$tmp/counts.tsv"; } \
		> "$out/jira/completeness.tsv"
	rm -r "$tmp"
	[[ "$(jq length "$out/jira/issues.json")" -gt 0 ]] || { echo "Jira export is empty" >&2; exit 1; }
else
	echo "JIRA_EMAIL or JIRA_API_TOKEN not set: Jira export skipped. Use Jira's own export instead (see docs/evidence-archive.md)."
fi

privacy_check "$out"

{
	echo "Evidence export created ${stamp}; commit history of ${ref} at $(git rev-parse --short "$ref")"
	echo "Pull requests: $(jq length "$out/github/pull-requests.json")"
	echo "Reviews: $(jq length "$out/github/reviews.json")"
	echo "CI runs: $(jq length "$out/github/ci-runs.json")"
	echo "Tags: $(jq -r 'map(.name) | join(", ")' "$out/github/tags.json")"
	if [[ -f "$out/jira/issues.json" ]]; then
		echo "Jira cards: $(jq length "$out/jira/issues.json")"
		echo "Jira changelog entries: $(jq '[.[].changelog | length] | add' "$out/jira/issues.json"), all complete (jira/completeness.tsv)"
		echo "Jira comments: $(jq '[.[].comments | length] | add' "$out/jira/issues.json"), all complete"
	fi
	echo "Privacy check: passed (no email addresses or credential patterns)"
} | tee "$out/SUMMARY.txt"

tar -czf "${out}.tar.gz" -C "$(dirname "$out")" "$(basename "$out")"
echo "Archive: ${out}.tar.gz"
