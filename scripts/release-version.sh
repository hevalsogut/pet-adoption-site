#!/usr/bin/env bash
# PET-52: prints the version of a release tag: v1.0.0 -> 1.0.0, or v1.0.0-rc1 -> 1.0.0-rc1 for a release
# candidate. Refuses every other tag. Used by .github/workflows/release.yml.
#
# Usage: scripts/release-version.sh <tag>
set -euo pipefail

tag="${1:?Usage: scripts/release-version.sh <tag>, for example v1.0.0 or v1.0.0-rc1}"
if [[ ! "$tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+(-rc[1-9][0-9]*)?$ ]]; then
	echo "Tag $tag is not of the form v<major>.<minor>.<patch> or v<major>.<minor>.<patch>-rc<number>." >&2
	exit 1
fi
echo "${tag#v}"
