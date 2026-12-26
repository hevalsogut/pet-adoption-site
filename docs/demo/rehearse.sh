#!/usr/bin/env bash
# PET-55: runs every step of the final demo script (docs/demo/final-demo.md) through the API and checks
# the status and the important parts of each answer. Stops at the first step that differs.
#
# Needs bash and curl, a running app and the second Applicant (docs/demo/seed-second-applicant.sql).
# It creates its own animals and applications, so it also works on a database that already has data.
#
# Usage: docs/demo/rehearse.sh [base-url]
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
BASE_URL="${BASE_URL%/}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
BODY=""
PASSED=0

fail() {
	echo "FAILED  $1" >&2
	exit 1
}

# request <user> <method> <path> [json-body]: prints the status and saves the body in $TMP/body.
request() {
	local user="$1" method="$2" path="$3" json="${4:-}"
	local password="$user"
	[[ "$user" == "applicant-b" ]] && password="applicant"
	local args=(-sS --max-time 20 -u "$user:$password" -X "$method" -o "$TMP/body" -w '%{http_code}')
	[[ -n "$json" ]] && args+=(-H 'Content-Type: application/json' -d "$json")
	curl "${args[@]}" "$BASE_URL$path"
}

# step <number> <user> <method> <path> <json-body or ""> <expected status> [text the body must contain]...
# A text that starts with "!" must not be in the body.
step() {
	local number="$1" user="$2" method="$3" path="$4" json="$5" expected="$6"
	shift 6
	local status
	status="$(request "$user" "$method" "$path" "$json")"
	BODY="$(cat "$TMP/body")"
	local line="step $number: $user $method $path"
	[[ "$status" == "$expected" ]] || fail "$line -> $status, expected $expected. Body: $BODY"
	local text
	for text in "$@"; do
		if [[ "$text" == "!"* ]]; then
			[[ "$BODY" != *"${text:1}"* ]] || fail "$line: the body must not contain ${text:1}. Body: $BODY"
		else
			[[ "$BODY" == *"$text"* ]] || fail "$line: the body does not contain $text. Body: $BODY"
		fi
	done
	PASSED=$((PASSED + 1))
	printf 'ok  %-4s %-11s %-4s %-32s %s\n' "$number" "$user" "$method" "$path" "$status"
}

# The first "id" in the last answer.
new_id() {
	[[ "$BODY" =~ \"id\":([0-9]+) ]] || fail "no id in: $BODY"
	echo "${BASH_REMATCH[1]}"
}

count() {
	grep -o -- "$1" <<<"$BODY" | wc -l | tr -d ' '
}

[[ "$(request applicant-b GET /api/me)" == 200 ]] ||
	fail "applicant-b cannot log in. Run docs/demo/seed-second-applicant.sql first."

echo "A. Luna: two applicants, one placement"
step 1 staff POST /api/animals '{"name":"Luna","species":"DOG","breed":"Mixed","age":3,"description":"Calm, good with children"}' 201 '"status":"AVAILABLE"'
luna="$(new_id)"
step 2 staff POST /api/animals '{"name":"Milo","species":"CAT","breed":"Tabby","age":2,"description":"Indoor cat"}' 201 '"status":"AVAILABLE"'
milo="$(new_id)"
step 3 applicant GET /api/animals "" 200 '"name":"Luna"' '"name":"Milo"'
step 4 applicant POST /api/applications "{\"animalId\":$luna}" 201 '"status":"SUBMITTED"'
a="$(new_id)"
step 5 applicant-b POST /api/applications "{\"animalId\":$luna}" 201 '"status":"SUBMITTED"'
b="$(new_id)"
step 6 applicant POST /api/applications "{\"animalId\":$luna}" 409 "You already have an open application for animal $luna."
step 7 applicant-b GET "/api/applications/$a" "" 404
step 8 staff POST "/api/applications/$a/review" "" 200 '"status":"IN_REVIEW"'
step 9 staff POST "/api/applications/$a/approve" '{"reason":"Experienced dog owner"}' 409 "A passed home check is required before approval."
step 10 staff PUT "/api/applications/$a/home-check" '{"result":"PASSED","note":"Secure garden, landlord agrees"}' 200 '"status":"IN_REVIEW"' '"result":"PASSED"'
step 11 staff POST "/api/applications/$a/approve" '{"reason":"Experienced dog owner, home check passed"}' 200 '"status":"APPROVED"'
step 12 staff GET "/api/animals/$luna" "" 200 '"status":"ON_HOLD"'
step 13 applicant GET "/api/applications/$a" "" 200 '"status":"APPROVED"' '!homeCheck'
step 14 staff POST "/api/applications/$b/review" "" 200 '"status":"IN_REVIEW"'
step 15 staff POST "/api/applications/$a/finalize" "" 403
step 16 manager POST "/api/applications/$a/finalize" "" 200 '"status":"FINALIZED"' '"animalStatus":"ADOPTED"'
step 17 applicant-b GET /api/applications/mine "" 200 "\"id\":$b,\"animalId\":$luna,\"status\":\"CLOSED\",\"statusReason\":\"animal placed\""
step 18 manager POST "/api/applications/$b/finalize" "" 409 "This animal already has a finalized application."
step 19 staff GET "/api/applications/$b/history" "" 200 '"newStatus":"CLOSED"' '"actorUsername":"manager"' '"reason":"animal placed"' '"actorUsername":"staff"' '"actorUsername":"applicant-b"'
[[ "$(count '"newStatus"')" == 3 ]] || fail "step 19: expected 3 history entries: $BODY"
step 20 staff GET "/api/animals/$luna/history" "" 200 '"newStatus":"ADOPTED"' '"newStatus":"ON_HOLD"'
[[ "$(count '"newStatus"')" == 2 ]] || fail "step 20: expected 2 history entries: $BODY"

echo "B. Milo: failed home check, then rejection"
step 21 applicant-b POST /api/applications "{\"animalId\":$milo}" 201 '"status":"SUBMITTED"'
c="$(new_id)"
step 22 staff POST "/api/applications/$c/review" "" 200 '"status":"IN_REVIEW"'
step 23 staff PUT "/api/applications/$c/home-check" '{"result":"FAILED","note":"Balcony has no net"}' 200 '"status":"IN_REVIEW"' '"result":"FAILED"'
step 24 staff POST "/api/applications/$c/approve" '{"reason":"Approve anyway"}' 409 "A passed home check is required before approval."
step 25 staff POST "/api/applications/$c/reject" '{"reason":"The balcony is not safe for a cat"}' 200 '"status":"REJECTED"' '"statusReason":"The balcony is not safe for a cat"'
step 26 staff GET "/api/animals/$milo" "" 200 '"status":"AVAILABLE"'

echo "C. Bella: two finalizations at the same time"
step 27 staff POST /api/animals '{"name":"Bella","species":"DOG","breed":"Beagle","age":4,"description":"Playful"}' 201 '"status":"AVAILABLE"'
bella="$(new_id)"
race=()
letters=abcdef # Steps 28 and 29 send more than one request: 28a, 28b, 29a to 29f.
for applicant in applicant applicant-b; do
	step "28${letters:${#race[@]}:1}" "$applicant" POST /api/applications "{\"animalId\":$bella}" 201 '"status":"SUBMITTED"'
	race+=("$(new_id)")
done
n=0
for id in "${race[@]}"; do
	step "29${letters:n++:1}" staff POST "/api/applications/$id/review" "" 200 '"status":"IN_REVIEW"'
	step "29${letters:n++:1}" staff PUT "/api/applications/$id/home-check" '{"result":"PASSED","note":"Suitable home"}' 200 '"result":"PASSED"'
	step "29${letters:n++:1}" staff POST "/api/applications/$id/approve" '{"reason":"Suitable home"}' 200 '"status":"APPROVED"'
done
for i in 0 1; do
	curl -sS --max-time 20 -u manager:manager -X POST -o "$TMP/race$i.body" -w '%{http_code}' \
		"$BASE_URL/api/applications/${race[$i]}/finalize" >"$TMP/race$i.status" &
done
wait
statuses="$(cat "$TMP/race0.status") $(cat "$TMP/race1.status")"
[[ "$statuses" == "200 409" || "$statuses" == "409 200" ]] ||
	fail "step 30: expected one 200 and one 409, got $statuses. Bodies: $(cat "$TMP"/race?.body)"
if [[ "$statuses" == "200 409" ]]; then winner="${race[0]}" loser="${race[1]}" refused="$TMP/race1.body"
else winner="${race[1]}" loser="${race[0]}" refused="$TMP/race0.body"; fi
grep -q "This animal already has a finalized application." "$refused" ||
	fail "step 30: the 409 has another reason: $(cat "$refused")"
PASSED=$((PASSED + 1))
echo "ok  30   manager     POST both finalize requests at once     $statuses"
step 31 staff GET "/api/applications/$winner" "" 200 '"status":"FINALIZED"'
step 31 staff GET "/api/applications/$loser" "" 200 '"status":"CLOSED"' '"statusReason":"animal placed"'
step 31 staff GET "/api/animals/$bella" "" 200 '"status":"ADOPTED"'

echo "All $PASSED requests or checks passed on $BASE_URL"
