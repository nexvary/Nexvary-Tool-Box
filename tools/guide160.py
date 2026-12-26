"""Fail the gate when the offline catalogue and the tested route inventory diverge."""
import csv
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
main = root / "app/src/main"
registry = (main / "java/com/nexvary/smartcleaner/ToolRegistry.java").read_text()
routes = re.findall(r'new Tool\("([^"]+)", .*?, (\w+Activity)\.class, "[^"]*"\)', registry)
assert routes and len(routes) == len(dict(routes))
with (root / "docs/qualification/160/TOOLS-MATRIX.csv").open(encoding="utf-8-sig") as stream:
    rows = list(csv.DictReader(stream))
assert len(rows) == len(routes)
tested = {row["Tool ID"]:row["Activity"] for row in rows if row["Status"] in {
    "PASS","FAIL","PARTIAL","NOT RUN","BLOCKED","FIELD TEST REQUIRED","NOT APPLICABLE"}}
assert tested == dict(routes)
guides = {}
for part in (1,2,3):
    for line in (main / f"assets/guide{part}.tsv").read_text().splitlines():
        key,ar,en = line.split("\t")
        assert key not in guides, key
        assert len(re.findall("[ء-ي]",ar)) > 45 and len(re.findall("[a-zA-Z]",en)) > 60, key
        assert "|" in ar and "|" in en, key
        guides[key] = ar,en
assert guides.keys() == tested.keys(), guides.keys() ^ tested.keys()
for language in (0,1):
    assert len(set(entry[language] for entry in guides.values())) == len(routes)
print(len(routes),"registered routes have distinct bilingual guides and a qualification status")
