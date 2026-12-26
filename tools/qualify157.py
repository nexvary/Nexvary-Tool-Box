"""Validate immutable navigation contracts. This gate does not certify device execution."""
from collections import Counter
from pathlib import Path
import csv, hashlib, re, subprocess, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/com/nexvary/smartcleaner'
res=root/'app/src/main/res'
nav=root/'docs/navigation'
out=root/'docs/qualification/157'
def rows(p):
    with p.open(encoding='utf-8-sig') as f:
        return list(csv.DictReader(f))
def digest(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
tools=rows(nav/'tools.csv')
inventory=rows(nav/'inventory.csv')
assert digest(nav/'tools.csv')=='d602d339de73fcfd300a4036424d3a090ce4b31d88a640a70e2cedf89cdcb9c1'
assert digest(nav/'inventory.csv')=='8d5c72285f3319b7c548e723c3cafe8a27bce816c262820fab9567a5a0928250'
assert len({r['id'] for r in inventory})==257
assert Counter(r['kind'] for r in inventory)==dict(tool=71,control=158,dynamic=11,context=17)
assert Counter(r['tab'] for r in tools)==dict(zip('01234',[7,7,23,9,25]))
assert digest(res/'drawable/ic_launcher.xml')=='27fbda0f916776e5d77b4df49f763a3eadb287391c8e61b59c217446c831d606'
for row in rows(root/'ASSET-MANIFEST.csv'):
    assert digest(root/row['asset'])==row['sha256'],row
registry=(src/'ToolRegistry.java').read_text()
for row in tools:
    line,=[s for s in registry.splitlines() if 'new Tool("'+row['id']+'",' in s]
    assert all(v in line for v in ['", '+row['tab']+',','"'+row['ar']+'"','"'+row['en']+'"','R.drawable.ic_'+row['icon']+',',row['activity']+'.class, "'+row['direct_picker']+'"']),row
assert {r['id'] for r in inventory if r['kind']=='tool'}=={r['id'] for r in tools}
android='{http://schemas.android.com/apk/res/android}'
live=set()
for p in [*src.glob('*Activity.java'),src/'Dashboard.java',src/'BatchPanel.java']:
    code=p.read_text()
    for layout in re.findall(r'setContentView\(R.layout\.(\w+)',code):
        for node in ET.parse(res/'layout'/(layout+'.xml')).iter():
            key=node.get(android+'id','').split('/')[-1]
            if key and (node.tag in 'Button CheckBox ImageButton Switch Spinner SeekBar'.split() or node.get(android+'clickable')=='true' or key=='toolSearch'):
                live.add(p.stem+'.'+key)
    ids=Counter()
    for name in re.findall(r'(\w+)\.setOnClickListener\(',code):
        if not re.search(r'\b'+name+r'\s*=\s*findViewById',code):
            ids[name]+=1
            live.add(f'{p.stem}.{name}.dynamic.{ids[name]}')
base={r['id'] for r in inventory if r['kind'] in ('control','dynamic')}
# Preserve the frozen 157 matrix while requiring each new explicit contact.
expected_live=base|{'AboutActivity.aboutNetwork','MainActivity.options161','MainActivity.pause161','MainActivity.cancel161',
    'AllInOneHubActivity.dashboard162','AllInOneHubActivity.contrast162','Dashboard.button.dynamic.1',
    'DualPaneFileManagerActivity.action.dynamic.1','DualPaneFileManagerActivity.t.dynamic.2',
    'BatchResizeActivity.batchAdvanced164','BatchImageCompressorActivity.batchAdvanced164','BatchPanel.start.dynamic.1',
    'ImageToolsActivity.paper165','DocumentScannerActivity.import165','PdfToolsActivity.arrange165','SubtitleVideoActivity.timing166','SafeSessionActivity.duration168','LocalBackupActivity.portable168'}
assert live==expected_live,(live-expected_live,expected_live-live)
assert 'R.id.aboutNetwork,Intent.ACTION_VIEW,"https://nexvary.net/"' in (
    root/'app/src/androidTest/java/com/nexvary/smartcleaner/External159Test.java').read_text()
for p in subprocess.check_output(['git','ls-files'],cwd=root,text=True).splitlines():
    f=root/p
    if not f.is_file():continue
    assert f.suffix.lower() not in {'.jks','.keystore','.p12','.pem','.nvy','.nva','.apk','.aab'},p
    if f.suffix in {'.java','.gradle','.xml','.py','.yml','.properties','.md'}:
        assert not re.search(rb'-----BEGIN [A-Z ]*PRIVATE KEY-----|gh[pousr]_[A-Za-z0-9]{35,}',f.read_bytes()),p
for name,expected in [('TOOLS',tools),('ACTION',inventory)]:
    path=out/(name+'-MATRIX-157.csv')
    if not path.exists():
        print(name,'matrix not recorded yet')
        continue
    matrix=rows(path)
    assert len(matrix)==len(expected) and {m['ID'] for m in matrix}=={m['id'] for m in expected}
    for m in matrix:
        if m['Status']=='PASS':
            assert m['Test Method'] and m['Evidence'] and (out/m['Evidence']).is_file(),m['ID']
    print(name,Counter(m['Status'] for m in matrix))
print('Static contracts verified. Device coverage reported separately.')
