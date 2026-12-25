#!/usr/bin/env bash
# PET-52: saves the test environment's database to a file. Take a backup before you deploy a new version:
# a rollback changes the app, not the database (docs/deployment.md).
#
# Usage: scripts/backup-db.sh [file]      default: backups/<date>-<time>.dump
# Restore it with scripts/restore-db.sh.
set -euo pipefail

FILE="${1:-}"
[[ -n "$FILE" ]] || FILE="$(cd "$(dirname "$0")/.." && pwd)/backups/$(date +%Y%m%d-%H%M%S).dump"
mkdir -p "$(dirname "$FILE")"
FILE="$(cd "$(dirname "$FILE")" && pwd)/$(basename "$FILE")"
cd "$(dirname "$0")/.."

if [[ -e "$FILE" ]]; then
	echo "$FILE already exists. Choose another name." >&2
	exit 1
fi

compose() {
	docker compose -p pet-adoption-test --env-file deploy/test.env "$@"
}

# Written under a temporary name first, so a backup that failed half-way never looks like a good one.
trap 'rm -f "$FILE.part"' EXIT
# The variables are set inside the db container by compose.yaml.
# shellcheck disable=SC2016
compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" --format=custom' >"$FILE.part"
compose exec -T db pg_restore --list <"$FILE.part" >/dev/null
mv "$FILE.part" "$FILE"
echo "Backup saved to $FILE ($(wc -c <"$FILE" | tr -d ' ') bytes)."
