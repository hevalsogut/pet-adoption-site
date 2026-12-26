#!/usr/bin/env bash
# PET-78: regression checks for the privacy check in scripts/export-evidence.sh (--check-only).
# Uses only synthetic data in a temporary folder. Exits 0 when every case gives the expected exit
# code and no planted value appears in the output.
# Usage: scripts/test-export-evidence.sh
set -uo pipefail

cd "$(dirname "$0")/.."
script="scripts/export-evidence.sh"
work="$(mktemp -d)"
trap 'chmod -R u+rw "$work" 2>/dev/null; rm -rf "$work"' EXIT
failures=0

# Planted values. They are synthetic and only exist in this test.
token="ghp_$(printf 'a%.0s' {1..36})"
password="hunter2secret"
email="someone@example.org"

mkdir -p "$work/clean" "$work/credential" "$work/password" "$work/email" "$work/unreadable" "$work/shim"
printf '{"body":"DB_PASSWORD=petadoption, password: applicant, see [email removed]"}\n' > "$work/clean/a.json"
printf '{"body":"line one"}\n{"body":"token %s"}\n' "$token" > "$work/credential/a.json"
printf '{"body":"password=%s"}\n' "$password" > "$work/password/a.json"
printf 'contact %s here\n' "$email" > "$work/email/n.txt"
printf '{"a":1}\n' > "$work/unreadable/a.json"
chmod 000 "$work/unreadable/a.json"

# A grep that fails only when it is used as the synthetic-password exclusion filter (grep -viE).
cat > "$work/shim/grep" <<EOF
#!/usr/bin/env bash
if [[ "\${1:-}" == "-viE" ]]; then exit 2; fi
exec $(command -v grep) "\$@"
EOF
chmod +x "$work/shim/grep"

expect() { # expect <name> <expected-exit> <folder> [PATH prefix]
	local name="$1" want="$2" dir="$3" prefix="${4:-}" got output
	output="$(PATH="${prefix:+$prefix:}$PATH" "$script" --check-only "$dir" 2>&1)"
	got=$?
	if [[ "$got" -ne "$want" ]]; then
		echo "FAIL ${name}: exit ${got}, expected ${want}"
		failures=$((failures + 1))
	elif grep -qF -e "$token" -e "$password" -e "$email" <<< "$output"; then
		echo "FAIL ${name}: a planted value appears in the output"
		failures=$((failures + 1))
	else
		echo "ok   ${name}: exit ${got}"
	fi
}

expect "clean, only synthetic values" 0 "$work/clean"
expect "credential token" 1 "$work/credential"
expect "password assignment" 1 "$work/password"
expect "email in a non-JSON file" 1 "$work/email"
expect "missing folder" 2 "$work/missing"
expect "unreadable file" 2 "$work/unreadable"
expect "error in the exclusion filter" 2 "$work/password" "$work/shim"

if [[ "$failures" -gt 0 ]]; then
	echo "${failures} case(s) failed"
	exit 1
fi
echo "All privacy-check cases passed"
