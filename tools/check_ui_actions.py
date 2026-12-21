#!/usr/bin/env python3
from pathlib import Path
import re, sys, collections

ROOT=Path(__file__).resolve().parents[1]
JAVA=ROOT/'app/src/main/java/com/nexvary/smartcleaner'
LAYOUT=ROOT/'app/src/main/res/layout'
MANIFEST=ROOT/'app/src/main/AndroidManifest.xml'

java_files={p.name:p.read_text(errors='ignore') for p in JAVA.glob('*.java')}
java_text='\n'.join(java_files.values())
manifest=MANIFEST.read_text(errors='ignore')
errors=[]
buttons=[]
clickables=[]

# Listener/binder evidence accepted by the project.
BINDER_MARKERS=(
    'setOnClickListener','bind(','bindTool(','bindOpen(','wire(',
    'setupButton(','launch(','setOnLongClickListener','setOnTouchListener'
)

def action_evidence(view_id:str)->bool:
    token='R.id.'+view_id
    for src in java_files.values():
        for m in re.finditer(re.escape(token),src):
            ctx=src[max(0,m.start()-240):min(len(src),m.end()+340)]
            if any(marker in ctx for marker in BINDER_MARKERS):
                return True
            # Handle: Button foo = findViewById(R.id.x); ... foo.setOnClickListener(...)
            mm=re.search(r'([A-Za-z_][A-Za-z0-9_]*)\s*=\s*findViewById\(R\.id\.'+re.escape(view_id)+r'\)',ctx)
            if mm:
                var=mm.group(1)
                if re.search(r'\b'+re.escape(var)+r'\.setOnClickListener\s*\(',src):
                    return True
    return False

for p in LAYOUT.glob('*.xml'):
    text=p.read_text(errors='ignore')
    ids=re.findall(r'android:id="@\+id/([A-Za-z0-9_]+)"',text)
    for k,v in collections.Counter(ids).items():
        if v>1: errors.append(f'{p.name}: duplicate id {k} x{v}')

    for tag in re.findall(r'<Button\b[^>]*>',text,re.S):
        m=re.search(r'android:id="@\+id/([A-Za-z0-9_]+)"',tag)
        if not m:
            errors.append(f'{p.name}: Button without id')
            continue
        bid=m.group(1); buttons.append((p.name,bid))
        if f'R.id.{bid}' not in java_text:
            errors.append(f'{p.name}: Button {bid} is not referenced by Java')
        elif not action_evidence(bid):
            errors.append(f'{p.name}: Button {bid} has no click/binder evidence')

    for tag in re.findall(r'<(?:LinearLayout|TextView|ImageView|FrameLayout)\b[^>]*android:clickable="true"[^>]*>',text,re.S):
        m=re.search(r'android:id="@\+id/([A-Za-z0-9_]+)"',tag)
        if m:
            cid=m.group(1); clickables.append((p.name,cid))
            if f'R.id.{cid}' not in java_text:
                errors.append(f'{p.name}: clickable {cid} is not referenced by Java')
            elif not action_evidence(cid):
                errors.append(f'{p.name}: clickable {cid} has no click/binder evidence')

classes={p.stem for p in JAVA.glob('*.java')}
for p in JAVA.glob('*.java'):
    text=p.read_text(errors='ignore')
    for target in re.findall(r'new\s+Intent\s*\([^,]+,\s*([A-Za-z0-9_]+)\.class\s*\)',text):
        if target not in classes:
            errors.append(f'{p.name}: missing navigation target class {target}')
        if target.endswith('Activity') and f'android:name=".{target}"' not in manifest:
            errors.append(f'{p.name}: Activity {target} missing from manifest')

import csv
with (ROOT/'docs/navigation/tools.csv').open(encoding='utf-8') as file:
    tools=list(csv.DictReader(file))
def validate_registry(source):
    entries=re.findall(r'new Tool\("([^"]+)", (\d), .*?, (\w+Activity)\.class, "([^"]*)"\)',source)
    expected={(t['id'],t['tab'],t['activity'],t['direct_picker']) for t in tools}
    if len(expected)!=71 or set(entries)!=expected or len({x[0] for x in entries})!=len(entries):
        raise ValueError('missing, duplicated or misrouted action')
    for key,tab,activity,mime in entries:
        if activity not in classes or f'android:name=".{activity}"' not in manifest:
            raise ValueError('missing activity '+activity)
    if {x[1] for x in entries}!=set('01234'):
        raise ValueError('missing tab')
registry=java_files['ToolRegistry.java']
validate_registry(registry)
line=next(line for line in registry.splitlines() if 'new Tool("' in line)
for broken in (registry.replace(line,''), registry+'\n'+line):
    try:validate_registry(broken)
    except ValueError:continue
    errors.append('negative registry test unexpectedly passed')
print('71 routes, missing and duplicate controls verified')
required=[
 ('AllInOneHubActivity.java','R.id.hubExit','explicit Exit button'),
 ('AllInOneHubActivity.java','finishAffinity()','explicit Exit closes task'),
 ('AllInOneHubActivity.java','SessionGuard.unlocked = false','explicit Exit locks session'),
 ('BaseActivity.java','super.onBackPressed()','subpage Back navigation'),
 ('AllInOneHubActivity.java','else if(tab!=0)select(0)','home Back branch'),
 ('BaseActivity.java','finishAffinity()','home Back exits task'),
 ('AboutActivity.java','R.id.aboutWebsite','Website row'),
 ('AboutActivity.java','R.id.aboutFacebook','Facebook row'),
 ('AboutActivity.java','R.id.aboutEmail','Email row'),
 ('AboutActivity.java','R.id.aboutYouTube','YouTube row'),
 ('AboutActivity.java','R.id.aboutX','X row'),
 ('AboutActivity.java','Intent.ACTION_VIEW','external-link action'),
]
for filename,needle,label in required:
    p=JAVA/filename
    if not p.exists() or needle not in p.read_text(errors='ignore'):
        errors.append(f'{label}: missing ({filename}: {needle})')

# Current product scope explicitly excludes Quran.
for p in list(JAVA.glob('*'))+list((ROOT/'app/src/main/res').rglob('*'))+list((ROOT/'app/src/main/assets').glob('*')):
    if p.is_file():
        if 'quran' in p.name.lower() or 'mushaf' in p.name.lower():
            errors.append(f'Quran artifact still present: {p.relative_to(ROOT)}')
        if p.suffix.lower() in {'.java','.xml','.txt','.json'}:
            t=p.read_text(errors='ignore')
            if re.search(r'Quran|quran|قرآن|قرءان',t):
                errors.append(f'Quran reference still present: {p.relative_to(ROOT)}')

if errors:
    print('UI ACTION GATE: FAIL')
    for e in errors: print(' -',e)
    sys.exit(1)

print(f'UI ACTION GATE: PASS — {len(buttons)} Buttons + {len(clickables)} explicit clickable rows have action evidence')
