"""Check Build 158 evidence and historical denominators. Run from repository root."""
import csv
import json
import re
from pathlib import Path

root = Path('docs/qualification/158')
nav = Path('docs/navigation')


def records(file):
    with file.open(encoding='utf-8-sig', newline='') as stream:
        return list(csv.DictReader(stream))


def check(base, key, expected, status='Status', evidence='Evidence'):
    rows = records(base.with_suffix('.csv'))
    assert [x[key] for x in rows] == expected and len(set(expected)) == len(expected)
    assert rows == json.loads(base.with_suffix('.json').read_text())
    md = base.with_suffix('.md').read_text().splitlines()
    assert len(md) == len(rows) + 2
    passed = 0
    for line, row in zip(md[2:], rows):
        assert line == '|' + '|'.join(v.replace('|', '&#124;').replace('\n', ' ') for v in row.values()) + '|'
        proof = (base.parent / row[evidence]).resolve()
        assert proof.is_relative_to(root.resolve()) and proof.is_file() and proof.stat().st_size
        state = row[status]
        assert state in ('PASS','PARTIAL','FAILED','BLOCKED','FIELD TEST PENDING','NOT TESTED')
        if state != 'PASS':
            continue
        assert row['Evidence Level'] in ('L4','L5','STATIC_VERIFIED','LAB_VERIFIED')
        if status == '158':
            assert int(row['عدد العينات']) > 0 and row['الاختبار'].strip()
            if row[key] == 'TB13-34':
                assert records(proof)
        else:
            assert row['Evidence Level'] in ('L4','L5') and row['Positive'] == 'PASS'
            klass, method = row['Test Method'].split('.')
            for api in row['Android API'].split(','):
                current = {}
                seen = False
                for item in proof.read_text().splitlines():
                    if not item.startswith(api + ' '):
                        continue
                    if 'INSTRUMENTATION_STATUS: ' in item:
                        name, _, value = item.split(': ', 1)[1].partition('=')
                        current[name] = value.split('.')[-1]
                    if 'INSTRUMENTATION_STATUS_CODE:' in item:
                        if (current.get('class'), current.get('test')) == (klass, method):
                            seen |= item.endswith(': 0')
                        current.clear()
                assert seen, (row[key], api)
        passed += 1
    print(f'{base.name} {passed}/{len(rows)} = {passed/len(rows):.2%}')


assert __debug__, 'Checks require normal Python mode'
tools = [x['id'] for x in records(nav / 'tools.csv')]
actions = [x['ID'] for x in records(root.parent / '157/ACTION-MATRIX-157.csv')]
assert len(tools) == 71 and len(actions) == 257
assert [x['ID'] for x in records(root / 'CONTROL-INVENTORY-158.csv')] == actions
check(nav / 'ACCEPTANCE-158', 'Requirement ID', [f'TB13-{i:02}' for i in range(1,37)], '158', 'الدليل')
check(root / 'TOOLS-MATRIX-158', 'Tool ID', tools)
check(root / 'ACTION-MATRIX-158', 'ID', actions)
for item in records(root / 'results/runs.csv'):
    assert re.fullmatch(r'https://github.com/nexvary/Nexvary-Tool-Box/actions/runs/' + item['Run'] + r'/job/[0-9]+', item['Link'], re.I)
