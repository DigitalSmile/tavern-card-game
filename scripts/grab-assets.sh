#!/usr/bin/env bash
# Collects card art, premium videos, voice lines, the frame set, card backs and current attributes from
# the card database for every card in the dump, then prints card-import's report on the dump.
#
#   scripts/grab-assets.sh <data.json> [out-dir] [extra grab options...]
#
# Example (starter-deck factions only):
#   scripts/grab-assets.sh ~/Downloads/data.json dump --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT"
#
# Needs a JDK 25: set JAVA_HOME, or the IntelliJ-installed Corretto 25 is used.
set -euo pipefail

if [[ $# -lt 1 ]]; then
  sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'
  exit 64
fi

data=$1
out=${2:-dump}
shift $(( $# >= 2 ? 2 : 1 ))

root=$(cd "$(dirname "$0")/.." && pwd)
if [[ -z "${JAVA_HOME:-}" ]]; then
  candidate=$(ls -d "$HOME"/.jdks/*25* 2>/dev/null | sort -V | tail -n 1 || true)
  [[ -n "$candidate" ]] && export JAVA_HOME=$candidate
fi

"$root/gradlew" -q -p "$root" :tools:installDist
tools="$root/tools/build/install/tavern-tools/bin/tavern-tools"

"$tools" grab --data "$data" --out "$out" "$@" || status=$?
"$tools" card-import --data "$data"
exit "${status:-0}"
