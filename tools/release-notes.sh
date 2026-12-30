#!/usr/bin/env bash
# Prints the section of CHANGELOG.md for a version, for the release on GitHub and through it for CurseForge (D-100).
#   bash tools/release-notes.sh v0.2.0-beta.1 [changelog]
# A version with a hyphen takes its own section or, if it has none, that of its base version (0.2.0).
# Fails if there is no section or it says nothing.
version="${1#v}"
changelog="${2:-$(dirname "$0")/../CHANGELOG.md}"

[ -n "$version" ] || { echo "Usage: release-notes.sh <version> [changelog]" >&2; exit 2; }
[ -f "$changelog" ] || { echo "$changelog not found" >&2; exit 1; }

has() { # version
    tr -d '\r' < "$changelog" | awk -v v="$1" '$1 == "##" && $2 "" == v "" { found = 1 } END { exit !found }'
}

section() { # version; the text under its title, without the blank lines around it. A # in a block of code is no title
    tr -d '\r' < "$changelog" | awk -v v="$1" '
        /^[ \t]*```/ { code = !code }
        !code && /^##?[ \t]/ { inside = ($1 == "##" && $2 "" == v ""); next }
        inside && /[^ \t]/ { printf "%s%s\n", blank, $0; blank = ""; said = 1; next }
        inside && said { blank = blank "\n" }'
}

for name in "$version" "${version%%-*}"; do
    has "$name" || continue
    notes="$(section "$name")"
    if [ -z "$notes" ]; then
        echo "The section \"## $name\" of the changelog is empty" >&2
        exit 1
    fi
    printf '%s\n' "$notes"
    exit 0
done

echo "The changelog has no section \"## $version\": write it before tagging" >&2
exit 1
