"""Bind each 158 action to successful instrumentation in this API job only."""
import csv
import os
import re
import sys
from pathlib import Path


def rows(path):
    with open(path, encoding="utf-8-sig", newline="") as stream:
        return list(csv.DictReader(stream))


def evidence(logs):
    passed, markers = set(), {}
    for log in logs:
        name = method = active = None
        pending = []
        for line in log.splitlines():
            if line.startswith("INSTRUMENTATION_STATUS: "):
                key, _, value = line[len("INSTRUMENTATION_STATUS: "):].partition("=")
                if key == "class":
                    name = value.rsplit(".", 1)[-1]
                elif key == "test":
                    method = value
                elif key in ("card158", "search159", "card_path159") and active:
                    pending.append((key, value.split()[0]))
            elif line.startswith("INSTRUMENTATION_STATUS_CODE: "):
                code = int(line.split()[-1])
                if code == 1:
                    active = (name, method)
                    pending = []
                elif code <= 0:
                    if code == 0 and name and method and active == (name, method):
                        test = name + "." + method
                        passed.add(test)
                        for item in pending:
                            markers.setdefault(item, set()).add(test)
                    active = None
                    pending = []
                name = method = None
    return passed, markers


def main(root, api):
    baseline = rows("docs/qualification/158/ACTION-MATRIX-158.csv")
    checks = rows("docs/qualification/159/ACTION-CHECKS.csv")
    expected = {r["ID"] for r in baseline}
    if len(checks) != 257 or len(expected) != 257 or {r["ID"] for r in checks} != expected:
        raise SystemExit("Action IDs differ from baseline")
    tools = set(re.findall(r'new Tool\("([^"]+)"', Path(
        "app/src/main/java/com/nexvary/smartcleaner/ToolRegistry.java").read_text()))
    if len(tools) != 71 or not tools <= expected:
        raise SystemExit("Tool ID mismatch")
    groups = (root / "verified159").read_text().splitlines()
    passed, markers = evidence((root / g).read_text() for g in groups)
    missing = []
    out = Path("app/build/reports/qualification159/ACTION-MATRIX-159.csv")
    with out.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["ID", "API", "Status159", "Scope", "Evidence159", "Source159"])
        for row in checks:
            key = row["ID"]
            methods = set(row["Required"].split("+"))
            ok = methods <= passed
            if key in tools:
                paths = markers.get(("card_path159", key), set())
                ok = (ok and paths and "Card158Test.everyCard" in markers.get(("card158", key), set())
                      and "Card158Test.viaSearch" in markers.get(("search159", key), set()))
                methods.update(paths)
            if not ok:
                missing.append(key)
            status = "LAB_VERIFIED" if ok else "REVIEW"
            proof = "+".join(sorted(methods & passed))
            writer.writerow([key, api, status, row["Scope"], proof, os.getenv("GITHUB_SHA", "local")])
            print("ACTION159", api, key, status, proof)
    print("Verified lab scopes", len(checks)-len(missing), "missing", missing)
    if missing:
        raise SystemExit(1)


if __name__ == "__main__":
    main(Path(sys.argv[1]), sys.argv[2])
