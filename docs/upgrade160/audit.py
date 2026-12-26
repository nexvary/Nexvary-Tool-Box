"""Regenerate the read-only 159 baseline from Git. Run here with Python 3."""
import csv, io, collections, hashlib, json, re, subprocess, tarfile, xml.etree.ElementTree as ET
from pathlib import Path

SHA = '177883f5fd2262dbb3f8579aa1852ac6c4802658'
archive = subprocess.check_output(['git', '-C', '../..', 'archive', SHA, 'app', 'gradle', 'tools', '.github', 'docs/qualification', 'ASSET-MANIFEST.csv', 'build.gradle', 'settings.gradle', 'gradle.properties'])
with tarfile.open(fileobj=io.BytesIO(archive)) as tar:
    files = {x.name:tar.extractfile(x).read() for x in tar if x.isfile()}
def write(path, header, rows):
    with open(path, 'w', encoding='utf-8-sig', newline='') as out:
        writer = csv.writer(out,lineterminator='\n')
        writer.writerow(header)
        writer.writerows(rows)
def read(path):
    return list(csv.DictReader(io.StringIO(files[path].decode('utf-8-sig'))))
src = {Path(p).stem:v.decode() for p,v in files.items() if p.startswith('app/src/main/') and p.endswith(('.java','.kt'))}
res = {p:ET.fromstring(v) for p,v in files.items() if p.startswith('app/src/') and p.endswith('.xml')}
attr='{http://schemas.android.com/apk/res/android}'
manifest=res['app/src/main/AndroidManifest.xml']
activities={a.get(attr+'name').split('.')[-1] for a in manifest.findall('./application/activity')}
checks = {x['ID']:x for x in read('docs/qualification/159/ACTION-CHECKS.csv')}
actions=read('docs/qualification/158/ACTION-MATRIX-158.csv')
assert set(checks)=={x['ID'] for x in actions}
registry=re.findall(r'new Tool\("([^"]+)", (\d), "([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)", "[^"]*", R.drawable.\w+, (\w+).class, "([^"]*)"\)', src['ToolRegistry'])
assert {x[0] for x in registry}=={x['ID'] for x in actions if x['Kind']=='tool'}
assert len(registry)==71
tabs=['Files','Media','Edit','Documents','Protection']
assert all(t[6] in activities and t[6] in src for t in registry)
for x in read('ASSET-MANIFEST.csv'):
    assert hashlib.sha256(files[x['asset']]).hexdigest()==x['sha256']
print('Registry, actions, manifest, asset digests consistent.')
print(collections.Counter(x[1] for x in registry),len(activities),len(src),len(res))
print('SBOM',len(json.loads(files['docs/qualification/159/NEXVARY-Tool-Box-159-SBOM.json'])['components']))
print('Asset hashes',len(read('ASSET-MANIFEST.csv')))
print(collections.Counter(p.split('/')[2] for p in files if p.endswith(('.java','.kt'))))
print(collections.Counter(p.split('/')[4] for p in files if p.startswith('app/src/main/res/')))
write('ACTION-BASELINE.csv', ['ID','Owner (historical)','Kind','Screen','AR','EN','159 required tests','159 scope'],[[r['ID'],r['Tool ID'],r['Kind'],r['Activity or Screen'],r['Arabic Label'],r['English Label'],checks[r['ID']]['Required'],checks[r['ID']]['Scope']] for r in actions])
sites=[]
for name,s in sorted(src.items()):
    for i,line in enumerate(s.splitlines(),1):
        for m in re.finditer(r'\b(setOn\w+Listener|setPositiveButton|setNegativeButton|setNeutralButton|setItems|setSingleChoiceItems|setMultiChoiceItems|registerForActivityResult)\s*\(',line):
            sites.append([name,i,m.start()+1,m[1]])
write('CALLBACKS.csv',['Class','Line','Column','Callback'],sites)
print(len(sites),len({r[0] for r in sites}))
write('SOURCE-INDEX.csv',['Path','Bytes','SHA-256','Review signals'],[[p,len(data),hashlib.sha256(data).hexdigest(),', '.join(sorted(set(re.findall(r'\b(?:SharedPreferences|RoomDatabase|SQLiteDatabase|deleteDocument|delete|requestPermissions|MediaStore|DocumentsContract|KeyStore|Cipher|FLAG_SECURE|ACTION_\w+|setOnClickListener|@?Test)\b',data.decode())))) if p.endswith(('.java','.kt')) else ''] for p,data in sorted(files.items()) if not p.startswith('docs/')])
# One input, output and known boundary per ToolRegistry row. Validate order by ID.
contracts="""universal_file_hub|document|routed viewer|Reader availability depends on type
dual_pane_file_manager|two trees and file|copy in selected tree|Copy, no general move guarantee
main|media or tree|review categories, deletion requests|Coverage limited by grants
folder_organizer|tree|counts by type|No automatic organization
duplicate_document_finder|tree|duplicate groups and reclaim estimate|Depth limit 40
zip_manager|ZIP|entry view or extracted files|ZIP only
local_backup|preferences, favorites or backup|settings backup or restored settings|No complete vault migration
image_preview|image|preview or edit handoff|Decoder limits
video_player|video|playback|Device codecs
audio_player|audio|playback|Device codecs
media_info|media|metadata|Missing tags possible
subtitle_video|video and SRT|subtitled playback|SRT format
color_palette|image|palette|Sampled colors
histogram|image|brightness distribution|Brightness only
image|image|JPEG or PNG|Re-encoding may discard metadata
image_pro|image, transformations|PNG|Bitmap memory
image_adjust|image, sliders|PNG|Bitmap memory
free_rotate|image, angle|PNG|Bitmap memory
pixelate|image, pixel size|PNG|Visual masking only
border_shadow|image, border sizes|PNG|Expanded dimensions
color_background_remover|image, tolerance|PNG|Color threshold
collage|up to four images|JPEG|Four images
meme_maker|image, text|JPEG|Rasterized text
watermark|image, text, opacity|PNG|Visual mark
batch_image_compressor|images|compressed copies and report|Review per-file failures
batch_resize|images, dimensions|resized copies and report|Review per-file failures
metadata_editor|JPEG, metadata|edited copy|JPEG only
audio_trim|audio, time range|trimmed audio|Supported tracks only
audio_convert|audio|M4A|Remux only
audio_extract|video|audio track|Requires audio stream
video_frame|video, time|JPEG frame|Decoder dependent
pdf_tools|PDF, page|single page|PDF permission and page bounds
pdf_merge|PDFs|merged PDF|No protected or signed edits
pdf_stamp|PDF, stamp|stamped PDF|Visual stamp only
image_to_pdf|images|PDF|Decoder limits
pdf_to_images|PDF|page images|Raster output
universal_converter|image or text|JPEG, PNG, WebP or text PDF|Offered conversions only
pdf_reader|PDF|rendered page|Not OCR
office_reader|OOXML|document preview|No full Office fidelity
pdf_text_search|PDF, query|matches|Requires extractable text
epub|EPUB|reading view|EPUB only
text_reader|text|text view|Encoding dependent
epub_search|EPUB, query|matches|Extractable text only
document_scanner|camera capture|photo for editing|External camera required
barcode_image_reader|image|decoded payload|Supported symbols only
qr_generator|text|QR image|Payload capacity
file_vault|files|encrypted entries or exports|Device key continuity
media_vault|images|encrypted entries, preview or exports|Image input
secure_archive|files or archive, password|encrypted archive or restore|Requires valid password
app_file_shredder|app file|overwrite and removal attempt|Flash storage erasure cannot be guaranteed
safe_open|document|integrity view or viewer|No safety guarantee
file_integrity|file|digest and extension check|Needs trusted comparison
secure_share|file|share intent|Recipient controls further access
checksum_compare|two files|digest comparison|No provenance check
digital_signature|file or file with signature|signature or verification|Key identity matters
virus_scan|selected APK|risk findings|No exhaustive malware detection
apps_analyzer|visible apps and usage|usage analysis|Usage access optional
security_center|visible apps, hash list|findings and history|Package visibility restrictions
security_snapshot|device state|snapshot or share intent|Point-in-time
scam_shield|local risk signals|guidance and settings links|Advisory only
link_scanner|link|risk indicators|Heuristic
scam_message|message|risk indicators|Heuristic
qr_payload_analyzer|QR text|risk indicators|Heuristic
scam_academy|built-in scenarios|educational guidance|Static content
safety_hub|device safety signals|shareable report|Point-in-time
emergency_shield|contact and incident|local contact or dialer|External dialer
banking_safety|device settings|checklist or settings link|Advisory only
safe_session|start or stop|saved state|No transaction isolation
password_generator|length and options|generated password|Clipboard exposure if copied
smart_clipboard|clipboard|local history|Sensitive content
clipboard_safety|clipboard|risk indicators|Heuristic"""
spec={r.split('|')[0]:r.split('|')[1:] for r in contracts.splitlines()}
assert set(spec)=={r[0] for r in registry}
extras={'image':'Rotate, grayscale, save JPEG/PNG, clean metadata','main':'Open, select, exclude, select all, delete','pdf_tools':'Export page','epub':'Read EPUB','media_info':'Read metadata','app_file_shredder':'Long-press, confirm destruction','file_integrity':'Calculate SHA-256 and compare extension','scam_academy':'Read scenarios','file_vault':'Export','media_vault':'Preview and export'}
risks={'main':'R1–R5','duplicate_document_finder':'R4','document_scanner':'R6','safe_session':'R7','file_vault':'R8','media_vault':'R8','local_backup':'R8','secure_archive':'R8','app_file_shredder':'R10'}
def access(key,tab):
    if key=='main': return 'READ_EXTERNAL_STORAGE ≤32 or READ_MEDIA_* ≥33, selected access ≥34, or SAF tree. Delete may require consent'
    if key=='dual_pane_file_manager':return 'SAF tree read/write'
    if key in ['folder_organizer','duplicate_document_finder']:return 'SAF tree read'
    if key=='document_scanner':return 'Camera intent URI write grant'
    if key in ['apps_analyzer','security_center']:return 'Visible apps, optional usage access'+(', URI read on hash import' if key=='security_center' else '')
    if key in ['file_vault','media_vault','secure_archive','local_backup']:return 'URI read on import, write on provider export'
    if key in ['smart_clipboard','clipboard_safety']:return 'Foreground clipboard'
    if key=='app_file_shredder':return 'App-specific storage'
    if key=='secure_share':return 'URI read, grant recipient read'
    if (tab!='4' and key!='qr_generator') or key in ['safe_open','file_integrity','checksum_compare','digital_signature','virus_scan']:return 'User-granted URI read'
    return 'No additional dangerous permission identified'
rows=[]
for key,tab,enCat,arCat,en,ar,activity,mime in registry:
    group=[r for r in actions if r['Tool ID']==key]
    labels=[x['English Label'] for x in group if x['Kind']!='tool']
    if key in extras: labels.append(extras[key])
    tests=list(dict.fromkeys(checks[r['ID']]['Required'] for r in group))
    rows.append([key,ar,en,tabs[int(tab)],arCat,enCat,activity,mime,' / '.join(labels),access(key,tab),*spec[key], ' / '.join(tests),risks.get(key,'No specific finding in triage'), 'BASELINE','NOT RUN'])
write('TOOLS-INVENTORY.csv',['Tool ID','AR','EN','Tab','Section AR','Section EN','Activity','Direct MIME filter','Subfunctions','Permission or access','Inputs','Outputs','Limits','Existing test references','Issues','Repair at 159 snapshot','160 functional verification at baseline'],rows)
