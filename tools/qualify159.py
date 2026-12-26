"""Build 159 evidence ledger. Never carry a historical pass into a new build."""
import csv
import os
from pathlib import Path
from collections import Counter

root = Path("docs/qualification/159")
out = Path("app/build/reports/qualification159")
out.mkdir(parents=True, exist_ok=True)

def rows(path):
    with path.open(encoding="utf-8-sig", newline="") as stream:
        return list(csv.DictReader(stream))

for name, key, total, previous, passed in [
    ("ACCEPTANCE","Requirement ID",36,Path("docs/navigation"),21),
    ("TOOLS-MATRIX","Tool ID",71,root.parent/"158",0),
    ("ACTION-MATRIX","ID",257,root.parent/"158",33),
]:
    data = rows(previous/(name+"-158.csv"))
    status = "158" if name=="ACCEPTANCE" else "Status"
    assert len(data)==len({r[key] for r in data})==total
    assert sum(r[status]=="PASS" for r in data)==passed
    with (out/(name+"-159.csv")).open("w",encoding="utf-8-sig",newline="") as stream:
        writer=csv.writer(stream)
        writer.writerow([key,"Scope","Baseline158","Status159","Evidence159","Source159"])
        for row in data:
            writer.writerow([row[key],row.get("المجال") or row.get("AR") or row.get("Arabic Label"),
                             row[status],"PENDING","",os.environ.get("GITHUB_SHA","local")])
    print(name,total,"historical passes",passed,"current status requires review")

for n in (6,10,100,500,1000):
    before=(root/"results"/f"before-{n}.tsv").read_bytes()
    assert len(before.splitlines())==n
    assert before==(root/"results"/f"after-{n}.tsv").read_bytes()
for name,total in [("FIELD-TEST",50),("UPGRADE",5)]:
    data=rows(root/(name+"-159.csv"))
    assert len(data)==total
    print(name, Counter(r["Status"] for r in data))
print("Evidence consistency only. Commercial approval remains on hold.")
