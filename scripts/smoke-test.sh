#!/usr/bin/env bash
# PET-18: checks that a deployed app is alive. Waits until GET <base-url>/actuator/health
# answers {"status":"UP"}, or fails after the timeout.
#
# Usage: scripts/smoke-test.sh [base-url] [timeout-seconds]
#        scripts/smoke-test.sh http://localhost:8180 120
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
TIMEOUT="${2:-120}"
HEALTH_URL="${BASE_URL%/}/actuator/health"

echo "Smoke test: waiting up to ${TIMEOUT}s for ${HEALTH_URL}"
deadline=$((SECONDS + TIMEOUT))
body=""
until body="$(curl -fsS --max-time 5 "$HEALTH_URL" 2>/dev/null)" && [[ "$body" == *'"status":"UP"'* ]]; do
	if ((SECONDS >= deadline)); then
		echo "Smoke test FAILED: ${HEALTH_URL} did not report UP within ${TIMEOUT}s." >&2
		echo "Last response: ${body:-no response}" >&2
		exit 1
	fi
	sleep 3
done

echo "Smoke test passed: ${HEALTH_URL} returned ${body}"
