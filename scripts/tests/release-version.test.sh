#!/usr/bin/env bash
# PET-52: tests of scripts/release-version.sh: which tags are releases and which version they give.
#
# Usage: scripts/tests/release-version.test.sh
set -uo pipefail
cd "$(dirname "$0")/../.."

failures=0
expect() { # expect <tag> <version, or "" if the tag must be refused>
	local actual
	actual="$(scripts/release-version.sh "$1" 2>/dev/null)" || actual=""
	if [[ "$actual" == "$2" ]]; then
		echo "ok      $1 -> ${2:-refused}"
	else
		echo "FAILED  $1 -> ${actual:-refused}, expected ${2:-refused}"
		failures=$((failures + 1))
	fi
}

expect v1.0.0 1.0.0
expect v0.1.0 0.1.0
expect v1.0.0-rc1 1.0.0-rc1
expect v1.0.0-rc12 1.0.0-rc12
for tag in 1.0.0 v1.0 v1.0.0.0 v1.0.0-rc v1.0.0-rc0 v1.0.0-RC1 v1.0.0-beta1 v1.0.0-rc1-fix vv1.0.0 "v1.0.0 "; do
	expect "$tag" ""
done

((failures == 0)) || exit 1
echo "All checks passed"
