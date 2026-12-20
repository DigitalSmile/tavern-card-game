#!/usr/bin/env bash
# Runs the calibration of game-flow 2.5 (ADR 0107) from the calibration bundle (Linux and macOS; on
# Windows calibrate.cmd). Steps: decks (the decks' round-robin, played once), tune (the Characters moved
# along the Ladder into their bands), final (the Characters' round-robin at the tuned Budgets, with the
# decks of step 1), install (the Budgets into roster/character, calibration.json into roster). Each step
# keeps its output in the run directory and is skipped when it is there, so a stopped run goes on where it
# was (the tuning from its checkpoint); a run/decks.json is checked first and played again when the cards,
# the decks or the game's code changed (ADR 0175), so one put back from an earlier run is reused when it
# can be. --from more goes on with a finished tuning from its checkpoint for --rounds more rounds, then
# plays the final and installs again. Bring back the roster and run directories.
#
#   ./calibrate.sh [options]
#   ./calibrate.sh --run bench 16 7 run/decks.json roster/deck/nr-control.json   # one command
#
#   --out DIR          the run directory (default run, beside this script)
#   --from STEP        start again from decks, tune or final, dropping that step's output and the later ones;
#                      more: go on with a finished tuning for --rounds more rounds, then final and install
#   --decks N          games per pair of the decks' round-robin, the final's too (default 40)
#   --tune N           games per pair while tuning (default 12)
#   --rounds N         tuning rounds at most (default 10)
#   --final N          games per pair of the final Characters' round-robin (default 40)
#   --seed N           the tuning's seed; the final run plays seed + 1 (default 1)
#   --no-install       keep the results in the run directory only
#
# Run it detached: nohup ./calibrate.sh > calibrate.out 2>&1 &
set -euo pipefail

root=$(cd "$(dirname "$0")" && pwd)
out=$root/run
from=""
deck_games=40
tune_games=12
rounds=10
final_games=40
seed=1
install=1

java=$root/runtime/bin/java
[[ -x "$java" ]] || java=${JAVA_HOME:+$JAVA_HOME/bin/}java
data=${TAVERN_DATA:-$root/data.json}
[[ -f "$data" ]] || { echo "no $data: put the dump there or set TAVERN_DATA" >&2; exit 66; }
log=""

calibrate() {
  local command=("$java" -Dtavern.data="$data" -Dtavern.roster="$root/roster" -cp "$root/lib/*"
    io.github.digitalsmile.tavern.sim.calibrate.CalibrationMain "$@")
  if [[ -n "$log" ]]; then
    (cd "$root" && "${command[@]}") | tee -a "$log"
  else
    (cd "$root" && "${command[@]}")
  fi
}

if [[ ${1:-} == --run ]]; then
  shift
  mkdir -p "$out"
  log=$out/commands.log
  printf '\n== %s %s\n' "$(date '+%F %T')" "$*" >> "$log"
  calibrate "$@"
  exit 0
fi

while [[ $# -gt 0 ]]; do
  case $1 in
    --out) out=$(cd "$root" && realpath -m "$2"); shift 2 ;;
    --from) from=$2; shift 2 ;;
    --decks) deck_games=$2; shift 2 ;;
    --tune) tune_games=$2; shift 2 ;;
    --rounds) rounds=$2; shift 2 ;;
    --final) final_games=$2; shift 2 ;;
    --seed) seed=$2; shift 2 ;;
    --no-install) install=0; shift ;;
    -h|--help) sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "unknown option $1 (--help)" >&2; exit 64 ;;
  esac
done

mkdir -p "$out"
decks=$out/decks.json
tune=$out/tune.json
final=$out/calibration.json
case $from in
  "") ;;
  decks) rm -f "$decks" "$tune" "$tune.checkpoint" "$out/tune.done" "$final" ;;
  tune) rm -f "$tune" "$tune.checkpoint" "$out/tune.done" "$final" ;;
  final) rm -f "$final" ;;
  more) rm -f "$out/tune.done" "$final" ;;
  *) echo "--from takes decks, tune, final or more" >&2; exit 64 ;;
esac
log=$out/calibrate.log

say() { printf '%s\n' "$@" | tee -a "$log"; }
step() { say "" "== $(date '+%F %T') $*"; }
count() { printf "%'d pairs x %d = %'d games" "$1" "$2" "$(($1 * $2))"; }
done_note() { [[ -f "$1" ]] && printf ' (done, skipped)'; return 0; }

deck_count=$(grep -o '"[a-z0-9-]*"' "$root/roster/deck/pool.json" | grep -vc '"decks"')
character_count=$(grep -o '"[a-z0-9-]*"' "$root/roster/character/roster.json" | grep -vc '"characters"')
deck_pairs=$((deck_count * (deck_count - 1) / 2))
character_pairs=$((character_count * (character_count - 1) / 2))
tune_note=$(done_note "$out/tune.done")
[[ -z "$tune_note" && -f "$tune.checkpoint" ]] && tune_note=" (resumes from its checkpoint)"
[[ -z "$(done_note "$out/tune.done")" && $from == more ]] && tune_note=" (goes on from its checkpoint for $rounds more rounds)"
step "calibration run"
say "  bundle:     $(paste -sd ';' "$root/version.txt" 2>/dev/null | sed 's/;/; /g' || echo 'no version.txt')" \
  "  machine:    $(nproc 2>/dev/null || sysctl -n hw.ncpu) cores, $(uname -srm)" \
  "  java:       $java" \
  "  cards:      $data" \
  "  roster:     $root/roster ($deck_count decks, $character_count Characters)" \
  "  run:        $out" \
  "  parameters: --decks $deck_games --tune $tune_games --rounds $rounds --final $final_games --seed $seed${from:+ --from $from}$([[ $install -eq 0 ]] && echo ' --no-install')" \
  "  1 decks:    the neutral Profile on every deck, $(count $deck_pairs "$deck_games"), seed $seed -> run/decks.json$([[ -f "$decks" ]] && printf ' (there: reused unless the cards, decks or code changed)')" \
  "  2 tune:     the Characters into their bands, up to $(count $character_pairs "$tune_games") a round (later rounds replay only the moved Characters' pairs), at most $rounds rounds, seed $seed -> run/tune.json$tune_note" \
  "  3 final:    the Characters at the tuned Budgets, $(count $character_pairs "$final_games"), seed $((seed + 1)), and the decks of run/decks.json -> run/calibration.json$(done_note "$final")" \
  "  4 install:  $([[ $install -eq 1 ]] && echo 'the tuned Budgets into roster/character, calibration.json into roster' || echo 'skipped (--no-install)')"

if [[ -f "$decks" ]]; then
  step "1 decks: checking run/decks.json against these cards, decks and code"
  if ! calibrate check-decks "$decks"; then
    say "  played again; the steps after it are dropped too (run/decks.json kept as run/decks.json.stale)"
    mv "$decks" "$decks.stale"
    rm -f "$tune" "$tune.checkpoint" "$out/tune.done" "$final"
  fi
fi

if [[ ! -f "$decks" ]]; then
  step "1 decks: $(count $deck_pairs "$deck_games"), seed $seed"
  calibrate decks "$deck_games" "$seed" "$decks.partial"
  mv "$decks.partial" "$decks"
fi

if [[ ! -f "$out/tune.done" ]]; then
  if [[ $from == more ]]; then
    [[ -f "$tune.checkpoint" ]] || { echo "--from more needs run/tune.json.checkpoint" >&2; exit 66; }
    step "2 tune: continued from its checkpoint for at most $rounds more rounds, $tune_games games a pair, seed $seed"
    calibrate tune "$tune_games" "$seed" "$rounds" "$tune" more
  elif [[ -f "$tune.checkpoint" ]]; then
    step "2 tune: resumed from its checkpoint, $tune_games games a pair, at most $rounds rounds, seed $seed"
    calibrate tune "$tune_games" "$seed" "$rounds" "$tune" resume
  else
    step "2 tune: $tune_games games a pair, at most $rounds rounds, seed $seed, starting from the decks' strengths in run/decks.json"
    calibrate tune "$tune_games" "$seed" "$rounds" "$tune" "$decks"
  fi
  touch "$out/tune.done"
fi

if [[ ! -f "$final" ]]; then
  step "3 final: the Characters at run/tune.json's Budgets, $(count $character_pairs "$final_games"), seed $((seed + 1)); the decks of run/decks.json"
  calibrate all "$final_games" "$deck_games" "$((seed + 1))" "$final.partial" "$tune" "$decks"
  mv "$final.partial" "$final"
fi

if [[ $install -eq 1 ]]; then
  step "4 install: the Budgets of run/tune.json into roster/character, run/calibration.json into roster"
  calibrate apply "$tune"
  cp "$final" "$root/roster/calibration.json"
fi

step "done; bring back the roster and run directories (zip them)"
