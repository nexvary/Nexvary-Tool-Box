from pathlib import Path
import re, sys, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
errors=[]
xml_files=list((root/'app/src/main/res').rglob('*.xml'))+[root/'app/src/main/AndroidManifest.xml']
for p in xml_files:
    try: ET.parse(p)
    except Exception as e: errors.append(f'XML {p.relative_to(root)}: {e}')

# Resource existence checks for @string, @color, @drawable, @layout ids used in XML/Java.
def values(kind):
    out=set()
    for p in (root/'app/src/main/res/values').glob('*.xml'):
        try:
            x=ET.parse(p).getroot()
            for n in x:
                if kind=='string' and n.tag=='string': out.add(n.attrib.get('name'))
                if kind=='color' and n.tag=='color': out.add(n.attrib.get('name'))
        except: pass
    return out
strings=values('string'); colors=values('color')
drawables={p.stem for p in (root/'app/src/main/res').glob('drawable*/*')}
layouts={p.stem for p in (root/'app/src/main/res/layout').glob('*.xml')}
for p in list((root/'app/src/main').rglob('*.xml'))+list((root/'app/src/main/java').rglob('*.java')):
    text=p.read_text(errors='ignore')
    text=re.sub(r'android\.R\.(?:layout|string|color|drawable)\.[A-Za-z0-9_]+','',text)
    for kind, names in [('string',strings),('color',colors),('drawable',drawables),('layout',layouts)]:
        pats=set(re.findall(rf'(?:@{kind}/|R\.{kind}\.)([A-Za-z0-9_]+)', text))
        for name in pats:
            if name not in names: errors.append(f'Missing {kind}/{name} referenced by {p.relative_to(root)}')

manifest=(root/'app/src/main/AndroidManifest.xml').read_text()
if 'android.permission.INTERNET' in manifest: errors.append('Privacy regression: INTERNET permission present')
if 'MANAGE_EXTERNAL_STORAGE' in manifest: errors.append('Play-policy regression: MANAGE_EXTERNAL_STORAGE present')

# Basic Java delimiter sanity.
for p in (root/'app/src/main/java').rglob('*.java'):
    t=p.read_text()
    if t.count('{') != t.count('}'): errors.append(f'Brace mismatch: {p.relative_to(root)}')


# AAPT2 rejects bare apostrophes in many Android string resources.
for sf in [root/'app/src/main/res/values/strings.xml', root/'app/src/main/res/values-ar/strings.xml']:
    if sf.exists():
        for n, line in enumerate(sf.read_text().splitlines(), 1):
            for m in re.finditer("'", line):
                if m.start() == 0 or line[m.start()-1] != '\\':
                    errors.append(f'Unescaped apostrophe in Android string resource: {sf.name}:{n}')
                    break


# Strict Java/API typo checks added in v12.0.5.
java_files=list((root/'app/src/main/java').rglob('*.java'))

KNOWN_BAD_ANDROID_METHODS={
    'setTextColorHint':'Use EditText.setHintTextColor(...)',
    'getTextColorHint':'Use getHintTextColors()/getCurrentHintTextColor() as appropriate',
}
for jf in java_files:
    src=jf.read_text()
    for bad,hint in KNOWN_BAD_ANDROID_METHODS.items():
        if bad+'(' in src:
            errors.append(f'Invalid Android API method {bad} in {jf.name}. {hint}')

# Catch common JDK classes that are used unqualified without an import.
COMMON_JDK={
    'MessageDigest':'java.security.MessageDigest',
    'SecureRandom':'java.security.SecureRandom',
}
for jf in java_files:
    src=jf.read_text()
    body=re.sub(r'(?m)^\s*(?:package|import)\s+.*?;\s*','',src)
    imports=set(re.findall(r'import\s+([^;]+);',src))
    for cls,fq in COMMON_JDK.items():
        if re.search(r'(?<![\w.])'+re.escape(cls)+r'\b',body):
            pkg=fq.rsplit('.',1)[0]
            if fq not in imports and pkg+'.*' not in imports:
                errors.append(f'Missing Java import {fq} in {jf.name}')

# Strict whitelist for common Android widget calls observed in this project.
# This does not try to replace android.jar; it catches spelling/API-name mistakes before Android Studio.
WIDGET_ALLOWED={
 'EditText': {'setId','getId','setImeOptions','setImportantForAutofill','setMinHeight','addOnLayoutChangeListener','setSaveEnabled','setError','setTypeface','setCompoundDrawablesRelative','setCompoundDrawablePadding','length','clearFocus','getWindowToken','hasFocus','addTextChangedListener','getText','setHint','setHintTextColor','setInputType','setPadding','setSingleLine','setText','setTextColor','setVisibility'},
 'Button': {'isEnabled','setAllCaps','setTypeface','setTextColor','getResources','setTextSize','setMinHeight','setGravity','setPadding','setCompoundDrawablePadding','setCompoundDrawablesWithIntrinsicBounds','setCompoundDrawablesRelativeWithIntrinsicBounds','setEnabled','setOnClickListener','setText','setVisibility'},
 'ImageView': {'setImageDrawable','setImageBitmap','setImageResource','setContentDescription','setPadding','setBackgroundResource','setOnClickListener'},
 'SeekBar': {'getProgress','setMax','setOnSeekBarChangeListener','setProgress'},
 'Spinner': {'getSelectedItemPosition','setAdapter','setOnItemSelectedListener','setOnTouchListener','setSelection'},
 'ListView': {'setOnItemClickListener','setAdapter','setOnItemLongClickListener'},
 'VideoView': {'pause','isPlaying','stopPlayback','getCurrentPosition','setMediaController','setOnPreparedListener','setVideoURI','start'},
}
for jf in java_files:
    src=jf.read_text()
    var_types={}
    for typ in WIDGET_ALLOWED:
        for m in re.finditer(r'\b'+typ+r'\s+([A-Za-z_][A-Za-z0-9_]*)\b',src):
            var_types[m.group(1)]=typ
    for var,typ in var_types.items():
        for m in re.finditer(r'\b'+re.escape(var)+r'\.([A-Za-z_][A-Za-z0-9_]*)\s*\(',src):
            method=m.group(1)
            if method not in WIDGET_ALLOWED[typ]:
                # Ignore a few false positives from reused single-letter locals by requiring a descriptive variable.
                if len(var)>1:
                    errors.append(f'Suspicious {typ} API call {var}.{method}() in {jf.name}')

if errors:
    print('VALIDATION FAILED')
    for e in errors: print('-',e)
    sys.exit(1)
print(f'VALIDATION OK: {len(xml_files)} XML files, {len(list((root/"app/src/main/java").rglob("*.java")))} Java files')
print('Privacy checks OK: no INTERNET, no MANAGE_EXTERNAL_STORAGE')
