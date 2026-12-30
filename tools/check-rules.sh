#!/usr/bin/env bash
# Rules 1 to 3 of AGENTS.md. Prints every file that breaks one and fails if there is any.
# It cannot see fully qualified names written without an import: runServer remains the last word on rule 3.
cd "$(dirname "$0")/.." || exit 1

main=src/main/java
failed=0

report() { # title, offending files
    if [ -n "$2" ]; then
        printf '%s\n%s\n\n' "$1" "$2"
        failed=1
    fi
}

# The only files that may name client code: a lambda passed to playToClient (D-028).
networks='/(Mobility|Sorcery|Combat|Anim|Murk|Progress|Ruin|Deep|Story|Foe)Network\.java$'

[ -d "$main" ] || { echo "$main not found"; exit 1; }

report "Rule 1: Epic Fight is mentioned in" \
    "$(grep -rliE 'yesman|epic.?fight' src build.gradle gradle.properties)"
report "Rule 2: a core package imports Minecraft or NeoForge in" \
    "$(grep -rlE '^import (static )?(net\.minecraft|net\.neoforged)' "$main" | grep '/core/')"
report "Rule 3: client code of the mod is referenced outside a client package in" \
    "$(grep -rlE '^import (static )?dev\.doomforge\..*\.client\.' "$main" | grep -v '/client/' | grep -vE "$networks")"
report "Rule 3: client code of the game is referenced outside a client package in" \
    "$(grep -rlE '^import (static )?(net\.minecraft\.client|net\.neoforged\.neoforge\.client|com\.mojang\.blaze3d)\.' "$main" | grep -v '/client/')"

[ "$failed" = 0 ] && echo "Project rules: clean"
exit "$failed"
