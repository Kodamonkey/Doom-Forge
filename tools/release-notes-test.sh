#!/usr/bin/env bash
# Checks release-notes.sh against a changelog of its own, and that the real one has notes for mod_version.
cd "$(dirname "$0")/.." || exit 1

changelog="$(mktemp)"
trap 'rm -f "$changelog"' EXIT
failed=0

expect() { # what, version, text expected or FAIL
    local got
    got="$(bash tools/release-notes.sh "$2" "$changelog" 2>/dev/null)" || got=FAIL
    if [ "$got" != "$3" ]; then
        printf '%s\n  expected: %s\n  got:      %s\n' "$1" "$3" "$got"
        failed=1
    fi
}

cat > "$changelog" <<'EOF'
# Changelog

How to write the next one.

## 0.3.0

## 0.2.0-beta.2

Second beta.

## 0.2.0 - 2027-01-01

First line.

### Added

- A thing.

## 0.10.0
Ten.

## 0.0.9

```bash
# A comment, not a title.
## Nor this.
```

After.

## 0.1.0

One.
EOF

expect "its own section, with its headings" v0.2.0 $'First line.\n\n### Added\n\n- A thing.'
expect "a beta with its own section" v0.2.0-beta.2 "Second beta."
expect "a beta without one takes that of its base" v0.2.0-beta.1 $'First line.\n\n### Added\n\n- A thing.'
expect "0.1.0 is not 0.10.0" v0.1.0 "One."
expect "0.10.0 is not 0.1.0" v0.10.0 "Ten."
expect "a block of code with #" v0.0.9 $'```bash\n# A comment, not a title.\n## Nor this.\n```\n\nAfter.'
expect "without the v" 0.1.0 "One."
expect "a version nobody wrote about" v0.4.0 FAIL
expect "a beta of a version nobody wrote about" v0.4.0-beta.1 FAIL
expect "part of a version" v0.1 FAIL
expect "an empty section" v0.3.0 FAIL
expect "an empty section, from a beta" v0.3.0-beta.1 FAIL
expect "no version" "" FAIL

sed -i 's/$/\r/' "$changelog"
expect "Windows line endings" v0.2.0-beta.2 "Second beta."
rm -f "$changelog"
expect "no changelog" v0.1.0 FAIL

version="$(sed -n 's/^mod_version=//p' gradle.properties | tr -d '\r')"
bash tools/release-notes.sh "$version" > /dev/null || failed=1

[ "$failed" = 0 ] && echo "Release notes: fine"
exit "$failed"
