#!/usr/bin/env python3
"""Regenerates the TAGS table of cards/.../script/ReferenceTags.java from card-import output.

Usage: scripts/reference-tags.py [dump/card-data/cards.json]

Scripted card ids are the six-digit `int` constants of the script classes. Categories keep the
dump's order; keywords are sorted. TOKENS lists the scripted cards the dump marks as tokens. Run it after adding scripts, then `./gradlew build`.
"""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SCRIPTS = ROOT / "cards/src/main/java/io/github/digitalsmile/gwent/cards/script"
TARGET = SCRIPTS / "ReferenceTags.java"


def scripted_ids():
    ids = set()
    for source in SCRIPTS.rglob("*.java"):
        ids.update(int(m) for m in re.findall(r"public static final int \w+ = (\d{6});", source.read_text()))
    return ids


def main():
    cards_json = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "dump/card-data/cards.json"
    cards = {c["id"]: c for c in json.loads(cards_json.read_text())["cards"]}
    lines = []
    for card_id in sorted(scripted_ids()):
        card = cards.get(card_id)
        if card is None:
            sys.exit(f"card {card_id} is not in {cards_json}")
        categories = ", ".join(f'"{c}"' for c in card["categories"])
        keywords = ", ".join(f'"{k}"' for k in sorted(card["keywords"]))
        lines.append(f"            Map.entry({card_id}, new Tags(List.of({categories}), Set.of({keywords})))")
    text = TARGET.read_text()
    start = text.index("    private static final Map<Integer, Tags> TAGS = Map.ofEntries(\n")
    start = text.index("\n", start) + 1
    end = text.index("\n    );\n", start)
    text = text[:start] + ",\n".join(lines) + text[end:]
    tokens = ", ".join(str(i) for i in sorted(scripted_ids()) if cards[i]["token"])
    text = re.sub(r"static final Set<Integer> TOKENS = Set\.of\([^)]*\);",
                  f"static final Set<Integer> TOKENS = Set.of({tokens});", text)
    TARGET.write_text(text)
    print(f"{len(lines)} scripted cards")


if __name__ == "__main__":
    main()
