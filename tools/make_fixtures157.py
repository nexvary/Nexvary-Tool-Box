"""Regenerate synthetic Android test inputs with PyMuPDF and FFmpeg."""
from pathlib import Path
import fitz,subprocess
base=Path('app/src/androidTest/assets')
for width,height in [(4000,3000),(6000,4000),(8000,6000),(12000,9000)]:
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','lavfi','-i',f'color=c=navy:s={width}x{height}','-frames:v','1','-threads','1',str(base/f'camera{width}.jpg')],check=True)
doc=fitz.open()
p=doc.new_page(width=720,height=480)
p.insert_text((44,72),'NEXVARY / A157')
p.insert_text((44,132),'اختبار',fontname='Amiri',fontfile='app/src/main/res/font/amiri.ttf',fontsize=32)
p=doc.new_page(width=320,height=500)
p.insert_image(fitz.Rect(0,0,300,300),filename=str(base/'test.png'))
doc.subset_fonts()
doc.save(base/'mixed157.pdf',garbage=4,deflate=True)
doc.save(base/'protected157.pdf',encryption=fitz.PDF_ENCRYPT_AES_256,user_pw='synthetic-only',owner_pw='lab-fixture')
