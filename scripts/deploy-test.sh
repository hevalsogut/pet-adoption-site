#!/usr/bin/env bash
# PET-18: deploys one version of the app image to the test environment with Docker Compose,
# then runs the smoke test. If Compose cannot start the version or the smoke test fails, and another
# version was running before, that version is deployed again (automatic rollback). The script still
# exits with an error then.
#
# Usage: scripts/deploy-test.sh <version>      for example: scripts/deploy-test.sh 1.0.0
# Rollback by hand: run it again with the previous version. See docs/deployment.md.
#
# Settings come from deploy/test.env. A variable already set in the shell wins over the file.
set -euo pipefail

VERSION="${1:?Usage: scripts/deploy-test.sh <version>, for example 1.0.0}"
cd "$(dirname "$0")/.."

ENV_FILE="deploy/test.env"
PROJECT="pet-adoption-test"
setting() { # Value from the shell if set, otherwise from the env file.
	local name="$1" value
	value="${!name:-}"
	[[ -n "$value" ]] || value="$(sed -n "s/^${name}=//p" "$ENV_FILE" | tr -d '\r')"
	echo "$value"
}
APP_IMAGE="$(setting APP_IMAGE)"
APP_PORT="$(setting APP_PORT)"
SMOKE_TIMEOUT="${SMOKE_TIMEOUT:-120}"

compose() {
	APP_IMAGE="$APP_IMAGE" APP_VERSION="$1" docker compose -p "$PROJECT" --env-file "$ENV_FILE" "${@:2}"
}

# The version running now, read from the app container's image tag; empty on the first deployment.
previous="$(docker ps --filter "label=com.docker.compose.project=${PROJECT}" \
	--filter "label=com.docker.compose.service=app" --format '{{.Image}}' | head -n 1)"
previous="${previous##*:}"

deploy() {
	echo "Deploying ${APP_IMAGE}:$1 to the test environment (project ${PROJECT}, port ${APP_PORT})"
	# --no-build: the test environment runs the released image, never a local build.
	# Checked here on purpose: deploy runs as an "if" condition, where Bash ignores "set -e". Without this
	# check, the old version could pass the smoke test for a version that never started (D-04, PET-52).
	if ! compose "$1" up -d --no-build; then
		echo "Docker Compose could not start version $1." >&2
		return 1
	fi
	scripts/smoke-test.sh "http://localhost:${APP_PORT}" "$SMOKE_TIMEOUT"
}

if deploy "$VERSION"; then
	echo "Version ${VERSION} is deployed to the test environment."
	exit 0
fi

echo "Deployment of ${VERSION} failed. Last app log lines:" >&2
compose "$VERSION" logs --tail 50 app >&2 || true

if [[ -n "$previous" && "$previous" != "$VERSION" ]]; then
	echo "Rolling back to the previous version ${previous}." >&2
	if deploy "$previous"; then
		echo "Rolled back: version ${previous} is running again." >&2
	else
		echo "Rollback to ${previous} failed as well. See docs/deployment.md." >&2
	fi
fi
exit 1
