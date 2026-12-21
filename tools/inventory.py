"""Build the owner-facing inventory, comparing navigation with the exported B155 directory."""
import csv, re, sys, xml.etree.ElementTree as ET
from pathlib import Path
root=Path(__file__).resolve().parents[1]
src=Path('app/src/main/java/com/nexvary/smartcleaner')
res=root/'app/src/main/res'
previous=Path(sys.argv[1])/src
folder=root/'docs/navigation'
old=(previous/'ToolDirectory.java').read_text()
tools=list(csv.DictReader((folder/'tools.csv').open()))
owners={t['activity']:t for t in tools}
tabs=['Files','Media','Edit','Documents','Protection']
def origin(activity):
    matches=[]
    for p in previous.glob('*Activity.java'):
        if re.search(r'\b'+activity+r'\.class',p.read_text()):
            matches.append(p.stem)
    if activity+'.class' in (previous/'UniversalFileRouter.java').read_text():
        matches.append('UniversalFileRouter')
    return ' | '.join(matches) or 'new'
def strings(lang):
    return {x.get('name'):x.text for x in ET.parse(res/('values'+lang)/'strings.xml').getroot()}
en,ar=strings(''),strings('-ar')
def route(owner):
    return tabs[int(owner['tab'])]+'/'+owner['section'] if owner else 'Shared'
def condition(s):
    return ' | '.join(dict.fromkeys(re.findall(r'ACTION_(?:OPEN_DOCUMENT_TREE|OPEN_DOCUMENT|CREATE_DOCUMENT|IMAGE_CAPTURE)|requestPermissions|ACTION_SEND|ACTION_VIEW|setType\("[^"]+"\)',s))) or 'in-app'
attr='{http://schemas.android.com/apk/res/android}'
rows=[]
ordinals={}
for t in tools:
    target=t['activity']
    text=(root/src/(target+'.java')).read_text()
    before=origin(target)
    if t['id']=='pdf_merge':before='PdfToolsActivity/mergePdfs'
    if t['id']=='safety_hub':before='SafetyHubActivity/shareSafetyReport'
    if t['id']=='image_preview':before='UniversalFileRouter to editor'
    rows.append([t['id'],'tool',route(t),t['en'],t['ar'],t['direct_picker'] or condition(text),before,target,'picker + read grant' if t['direct_picker'] else condition(text),t['en']+' ('+target+')','ScreenTest.routes / '+t['id']])
for p in sorted((root/src).glob('*Activity.java')):
    text=p.read_text()
    owner=owners.get(p.stem) or owners.get(p.stem.replace('Activity','PickerActivity'))
    if p.stem=='ImageToolsActivity':owner=owners['ImagePickerActivity']
    if p.stem=='EpubReaderActivity':owner=owners['EpubPickerActivity']
    if p.stem=='DetailsActivity':owner=owners['MainActivity']
    for layout in set(re.findall(r'setContentView\(R.layout.(\w+)',text)):
        for item in ET.parse(res/'layout'/(layout+'.xml')).iter():
            key=item.get(attr+'id','').split('/')[-1]
            if not key or not (item.tag in ['Button','CheckBox','ImageButton','Switch','Spinner','SeekBar'] or item.get(attr+'clickable')=='true' or key=='toolSearch'):continue
            title=item.get(attr+'text',item.get(attr+'contentDescription',item.get(attr+'hint',''))).split('/')[-1]
            rows.append([p.stem+'.'+key,'control',route(owner),en.get(title,key),ar.get(title,key),item.tag,p.stem if (previous/p.name).exists() and ('R.id.'+key) in (previous/p.name).read_text() else 'new',p.stem+'.'+key,condition(text),en.get(title,key),'exercise '+key+' and verify output/cancel'])
    for i,line in enumerate(text.splitlines(),1):
        for n,m in enumerate(re.finditer(r'(\w+)\.setOnClickListener\(',line)):
            key=m[1]
            if re.search(r'\b'+key+r'\s*=\s*findViewById',text):continue
            tag=f'{p.stem}.{key}'
            ordinals[tag]=ordinals.get(tag,0)+1
            rows.append([f'{tag}.dynamic.{ordinals[tag]}' ,'dynamic',route(owner),key,'إجراء '+key,'runtime',p.stem,p.stem+':'+str(i),condition(text),'callback '+key,'select generated row and check state'])
for name in ['PdfReader','EpubReader','OfficeReader','TextReader','ZipManager','VideoPlayer','AudioPlayer','ImagePreview']:
    owner=owners.get(name+'Activity') or owners[name.replace('EpubReader','Epub')+'PickerActivity']
    rows.append(['router.'+name,'context',route(owner),owner['en'],owner['ar'],'file URI','SafeOpen > UniversalFileRouter',name+'Activity','read grant + confirmation','Open selected file','same URI; back'])
for key,enName,arName,dest in [
 ('file.recent','Recent','الحديثة','UniversalFileHub'),('file.favorite','Favorite','المفضلة','UniversalFileHub'),
 ('settings.clear','Clear history','مسح السجل','file_hub'),('settings.frequency','Frequency','الأدوات المتكررة','file_hub'),
 ('settings.locale','Language','اللغة','AllInOneHub'),('settings.about','About','حول','About'),
 ('settings.exit','Lock and exit','قفل وخروج','finishAffinity'),('share.link','Shared link','رابط مشترك','LinkScanner'),
 ('share.message','Shared text','رسالة مشتركة','ScamMessage')]:
    rows.append([key,'context','Shared',enName,arName,'text/plain' if key.startswith('share') else 'tap',dest,dest,'unlocked',enName,'verify '+dest])
assert len(rows)==len(set(row[0] for row in rows))
with (folder/'inventory.csv').open('w',encoding='utf-8-sig') as f:
    w=csv.writer(f,lineterminator='\n');w.writerow('id kind section en ar input before after access_or_screen_requirements effect check'.split());w.writerows(rows)
print(len(rows),'entries')
