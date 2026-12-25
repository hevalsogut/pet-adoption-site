#!/usr/bin/env bash
# PET-52: replaces the test environment's database with a backup made by scripts/backup-db.sh.
# Everything saved after the backup is lost. The app is stopped and stays stopped: deploy the version that
# the backup belongs to next, with scripts/deploy-test.sh <version>.
#
# The backup is restored into a new database first. The current one is replaced only if that worked, so a
# broken file leaves the data as it was.
#
# Usage: scripts/restore-db.sh <file>
set -euo pipefail

FILE="${1:?Usage: scripts/restore-db.sh <file>}"
if [[ ! -r "$FILE" ]]; then
	echo "Cannot read $FILE." >&2
	exit 1
fi
FILE="$(cd "$(dirname "$FILE")" && pwd)/$(basename "$FILE")"
cd "$(dirname "$0")/.."

compose() {
	docker compose -p pet-adoption-test --env-file deploy/test.env "$@"
}
# Runs a shell command in the db container, where compose.yaml sets POSTGRES_USER and POSTGRES_DB.
in_db() {
	compose exec -T db sh -c "$1"
}

in_db 'PGOPTIONS=--client-min-messages=warning dropdb -U "$POSTGRES_USER" --if-exists "${POSTGRES_DB}_restore" && createdb -U "$POSTGRES_USER" "${POSTGRES_DB}_restore"' </dev/null
if ! in_db 'pg_restore -U "$POSTGRES_USER" -d "${POSTGRES_DB}_restore" --exit-on-error' <"$FILE"; then
	in_db 'dropdb -U "$POSTGRES_USER" "${POSTGRES_DB}_restore"' </dev/null || true
	echo "The backup could not be restored. The database was not changed." >&2
	exit 1
fi

compose stop app
in_db 'dropdb -U "$POSTGRES_USER" --force "$POSTGRES_DB" &&
	psql -q -U "$POSTGRES_USER" -d postgres -v ON_ERROR_STOP=1 -c "ALTER DATABASE \"${POSTGRES_DB}_restore\" RENAME TO \"$POSTGRES_DB\""' </dev/null
echo "Database restored from $FILE. The app is stopped: deploy the matching version with scripts/deploy-test.sh <version>."
