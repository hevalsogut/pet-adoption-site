#!/usr/bin/env bash
# PET-52: tests of scripts/deploy-test.sh without Docker. Stand-ins for docker and curl on the PATH decide
# which version starts and what answers on the health endpoint, so every failure can be produced on purpose.
#
# Usage: scripts/tests/deploy-test.test.sh
set -uo pipefail
cd "$(dirname "$0")/../.."

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
mkdir "$WORK/bin"

# docker ps: the image of the running app. docker compose ... up: fails for the versions in $CANNOT_START,
# and then the old container keeps running, as with the real command.
cat >"$WORK/bin/docker" <<'STUB'
#!/usr/bin/env bash
if [[ "$1" == "ps" ]]; then
	running="$(cat "$STATE/running")"
	[[ -z "$running" ]] || echo "ghcr.io/hevalsogut/pet-adoption-site:$running"
elif [[ " $* " == *" up "* ]]; then
	echo "up $APP_VERSION" >>"$STATE/calls"
	if [[ " $CANNOT_START " == *" $APP_VERSION "* ]]; then
		echo "Error response from daemon: cannot start $APP_VERSION" >&2
		exit 1
	fi
	echo "$APP_VERSION" >"$STATE/running"
fi
STUB
# curl: the health answer of the version that runs now. Unhealthy versions and an empty environment don't answer.
cat >"$WORK/bin/curl" <<'STUB'
#!/usr/bin/env bash
running="$(cat "$STATE/running")"
echo "health $running" >>"$STATE/calls"
[[ -n "$running" && " $UNHEALTHY " != *" $running "* ]] || exit 22
echo '{"status":"UP"}'
STUB
chmod +x "$WORK/bin/docker" "$WORK/bin/curl"

failures=0
# run_case <name> <running version or ""> <versions that cannot start> <unhealthy versions>: deploys 2.0.0.
run_case() {
	name="$1"
	export STATE="$WORK/state" CANNOT_START="$3" UNHEALTHY="$4"
	rm -rf "$STATE" && mkdir "$STATE" && : >"$STATE/calls" && echo "$2" >"$STATE/running"
	output="$(PATH="$WORK/bin:$PATH" SMOKE_TIMEOUT=0 scripts/deploy-test.sh 2.0.0 2>&1)"
	status=$?
}
check() { # check <description> <command>...
	if "${@:2}"; then
		echo "ok      $name: $1"
	else
		echo "FAILED  $name: $1"
		sed 's/^/          | /' <<<"$output"
		failures=$((failures + 1))
	fi
}
exits() { [[ "$status" == "$1" ]]; }
says() { [[ "$output" == *"$1"* ]]; }
silent_about() { [[ "$output" != *"$1"* ]]; }
running() { [[ "$(cat "$STATE/running")" == "$1" ]]; }
calls() { [[ "$(tr '\n' ',' <"$STATE/calls")" == "$1" ]]; }

DEPLOYED="Version 2.0.0 is deployed to the test environment."

run_case "healthy version" 1.0.0 "" ""
check "exits with 0" exits 0
check "reports the deployment" says "$DEPLOYED"
check "runs the new version" running 2.0.0

run_case "Compose cannot start the version, the old one still answers (D-04)" 1.0.0 "2.0.0" ""
check "exits with 1" exits 1
check "does not report a deployment" silent_about "$DEPLOYED"
check "says that Compose failed" says "Docker Compose could not start version 2.0.0."
check "rolls back, and smoke tests only the version it rolled back to" calls "up 2.0.0,up 1.0.0,health 1.0.0,"
check "reports the rollback" says "Rolled back: version 1.0.0 is running again."

run_case "version starts but is unhealthy" 1.0.0 "" "2.0.0"
check "exits with 1" exits 1
check "does not report a deployment" silent_about "$DEPLOYED"
check "reports the rollback" says "Rolled back: version 1.0.0 is running again."
check "runs the old version" running 1.0.0

run_case "the rollback cannot start either" 1.0.0 "2.0.0 1.0.0" ""
check "exits with 1" exits 1
check "reports the failed rollback" says "Rollback to 1.0.0 failed as well."
check "does not report a rollback" silent_about "Rolled back:"

run_case "first deployment fails" "" "2.0.0" ""
check "exits with 1" exits 1
check "has nothing to roll back to" silent_about "Rolling back"

if ((failures > 0)); then
	echo "$failures check(s) failed"
	exit 1
fi
echo "All checks passed"
