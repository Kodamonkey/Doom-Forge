#!/usr/bin/env bash
# slot.sh <game|pair|build> <command...> : waits for a free slot and enough free memory, runs the command, frees the slot.
S="$(cd "$(dirname "$0")" && pwd)"; kind=$1; shift
if [ -f "$S/no-games" ] && [ "$kind" != build ]; then cat "$S/no-games"; exit 76; fi
case $kind in game) pool=game; n=1; need=3300;; pair) pool=game; n=2; need=5000;; build) pool=build; n=1; need=2000;; *) echo "kind?"; exit 2;; esac
held=()
free_all() { for d in "${held[@]}"; do rm -f "$d/pid"; rmdir "$d" 2>/dev/null; done; held=(); }
trap free_all EXIT; trap 'exit 130' INT TERM
started=$SECONDS
while :; do
  # Whoever needs both places would never find them free at once: single games let them go first.
  if [ $pool = game ] && [ $n = 1 ] && [ $((SECONDS-started)) -lt ${SLOT_WAIT:-480} ] && ps -ef | grep -q "[s]lot.sh pair "; then sleep 5; continue; fi
  mb=$(awk '/MemFree/{print int($2/1024)}' /proc/meminfo)
  if [ "$mb" -ge "$need" ]; then
    for i in 1 2 $([ $pool = build ] && echo 3); do
      d="$S/slots/$pool-$i"
      if [ -f "$d/pid" ] && ! kill -0 "$(cat "$d/pid")" 2>/dev/null; then rm -f "$d/pid"; rmdir "$d" 2>/dev/null; fi
      if [ ${#held[@]} -lt $n ] && mkdir "$d" 2>/dev/null; then echo $$ > "$d/pid"; held+=("$d"); fi
    done
    [ ${#held[@]} -eq $n ] && break
    free_all
  fi
  if [ $((SECONDS-started)) -ge ${SLOT_WAIT:-480} ]; then echo "SLOT: no turn after ${SLOT_WAIT:-480}s (free memory ${mb} MB). Nothing was run. Try again."; exit 75; fi
  sleep $((3 + RANDOM % 4))
done
echo "SLOT: $kind after $((SECONDS-started))s, free memory ${mb} MB"
# Single games live faster unless they ask for a speed of their own (-Pspeed=1 is the usual one). Pairs never do.
if [ "$kind" = game ] && [ -z "$ORG_GRADLE_PROJECT_speed" ]; then export ORG_GRADLE_PROJECT_speed=$(cat "$S/speed" 2>/dev/null || echo 1); echo "SLOT: this game plays at speed $ORG_GRADLE_PROJECT_speed; add -Pspeed=1 to repeat at the usual one what fails"; fi
"$@"
