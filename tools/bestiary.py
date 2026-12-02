"""Writes domain/MoreSpecies.kt from tools/new/*.json (the newer four-frame species).

    python tools/bestiary.py            # all of them
    python tools/bestiary.py --drawn    # only those whose pictures are already cut
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/java/app/nightnest/domain/MoreSpecies.kt"
ART = ROOT / "app/src/main/res/drawable-nodpi"


def q(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def main():
    drawn = "--drawn" in sys.argv
    rows = []
    for f in sorted((ROOT / "tools/new").glob("*.json")):
        for s in json.loads(f.read_text(encoding="utf-8")):
            if drawn and not (ART / f"pet_{s['key']}_2.webp").exists():
                continue
            rows.append(s)
    lines = [
        "package app.nightnest.domain",
        "",
        "// Made by tools/bestiary.py from tools/new/*.json – edit the JSON, not this file.",
        "",
        "/** The newer species: four pictures each (hatchling, grown, asleep, traveller). */",
        "object MoreSpecies {",
        "    val all: List<Species> = listOf(",
    ]
    for s in rows:
        r = {"C": "COMMON", "U": "UNCOMMON", "R": "RARE"}[s["rarity"]]
        lines.append(
            f"        Species({q(s['key'])}, Family.{s['family']}, Rarity.{r}, Gift.{s['gift']}, {q(s['ru'])}, {q(s['en'])}, "
            f"{q(s['aboutRu'])}, {q(s['aboutEn'])}, {q(s.get('hintRu', ''))}, {q(s.get('hintEn', ''))}, {q(s.get('place', ''))}),"
        )
    lines += ["    )", "}", ""]
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print(len(rows), "species")


if __name__ == "__main__":
    main()
