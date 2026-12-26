package com.nexvary.smartcleaner;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Isolated Android fixtures. No external recipient, dialer or live files. */
public class Evidence159Test {
    final Flow159Test h=new Flow159Test();
    final JourneyTest j=h.lab;
    final Context c=h.c;
    @Before public void start(){j.setup();}
    @After public void end(){j.cleanup();}
    Intent capture(Runnable action){
        List<Intent> calls=new ArrayList<>();
        Instrumentation.ActivityMonitor m=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                calls.add(new Intent(intent));
                return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
            }
        };
        h.i.addMonitor(m);
        try{h.i.runOnMainSync(action);assertEquals(1,calls.size());return calls.get(0);}
        finally{h.i.removeMonitor(m);}
    }
    Intent tap(Activity a,int id){return capture(()->assertTrue(a.findViewById(id).performClick()));}
    @Test public void contact(){
        EmergencyShieldActivity a=j.fromCard(EmergencyShieldActivity.class,"emergency_shield",null);
        String name=TrustedContactStore.name(c),number=TrustedContactStore.phone(c);
        try{
            h.i.runOnMainSync(()->{a.name.setText("Lab");a.phone.setText("000000");});
            h.click(a,R.id.saveTrusted);
            assertEquals("Lab",TrustedContactStore.name(c));assertEquals("000000",TrustedContactStore.phone(c));
            Intent dial=tap(a,R.id.callTrusted);
            assertEquals(Intent.ACTION_DIAL,dial.getAction());assertEquals("tel:000000",dial.getDataString());
            h.click(a,R.id.emergencyMode);assertEquals(a.getString(R.string.emergency_steps),a.guide.getText().toString());
        }finally{TrustedContactStore.save(c,name,number);j.close(a);}
        BankingSafetyActivity b=j.fromCard(BankingSafetyActivity.class,"banking_safety",null);
        try{Intent d=tap(b,R.id.dialEmergency);assertEquals(Intent.ACTION_DIAL,d.getAction());assertNull(d.getData());}
        finally{j.close(b);}
    }
    Intent send(Intent chooser){
        assertEquals(Intent.ACTION_CHOOSER,chooser.getAction());
        Intent inner=chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertNotNull(inner);assertEquals(Intent.ACTION_SEND,inner.getAction());return inner;
    }
    @Test public void sharing()throws Exception{
        SecuritySnapshotActivity a=j.fromCard(SecuritySnapshotActivity.class,"security_snapshot",null);
        try{
            h.i.runOnMainSync(()->a.out.setText(""));
            h.click(a,R.id.refreshSnapshot);assertTrue(a.out.length()>0);
            Intent message=send(tap(a,R.id.shareSnapshot));
            assertEquals("text/plain",message.getType());
            assertTrue(message.getStringExtra(Intent.EXTRA_TEXT).startsWith(a.getString(R.string.snapshot_privacy)));
            assertFalse(message.hasExtra(Intent.EXTRA_STREAM));
        }finally{j.close(a);}
        Uri u=j.sample("lab159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        SecureShareActivity b=j.fromCard(SecureShareActivity.class,"secure_share",u);
        try{
            j.waitFor("verified digest",()->b.out.getText().toString().contains(sha));
            Intent file=send(tap(b,R.id.shareAfterCheck));
            assertEquals(u,(Uri)file.getParcelableExtra(Intent.EXTRA_STREAM));
            assertEquals(1,file.getFlags()&3);assertEquals("image/png",file.getType());
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void routes()throws Exception{
        Uri u=j.sample("lab-router.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        SafeOpenActivity a=j.fromCard(SafeOpenActivity.class,"safe_open",u);
        try{
            j.waitFor("analysis",()->a.findViewById(R.id.safeOpenContinue).isEnabled());
            Intent check=tap(a,R.id.safeOpenIntegrity);
            assertEquals(FileIntegrityActivity.class.getName(),check.getComponent().getClassName());assertEquals(u,check.getData());
            Intent view=tap(a,R.id.safeOpenContinue);
            assertEquals(ImagePreviewActivity.class.getName(),view.getComponent().getClassName());assertEquals(u,view.getData());
            String[] ext={"pdf","epub","docx","txt","zip","mp4","m4a","png"};
            Class<?>[] types={PdfReaderActivity.class,EpubReaderActivity.class,OfficeReaderActivity.class,TextReaderActivity.class,ZipManagerActivity.class,VideoPlayerActivity.class,AudioPlayerActivity.class,ImagePreviewActivity.class};
            for(int k=0;k<types.length;k++){
                Uri input=Uri.fromFile(new File(c.getCacheDir(),"routing."+ext[k]));
                Intent route=capture(()->UniversalFileRouter.open(a,input));
                assertEquals(types[k].getName(),route.getComponent().getClassName());
                assertEquals(input,route.getData());assertEquals(1,route.getFlags()&3);
            }
        }finally{j.close(a);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    void output(Activity a,int id,TextView status,String folder,String mime,int w,int height){
        File dir=new File(c.getExternalFilesDir(null),folder);
        Set<String> before=new HashSet<>();
        if(dir.list()!=null)Collections.addAll(before,dir.list());
        h.click(a,id);
        j.waitFor("new image "+mime,()->{
            File[] list=dir.listFiles();if(list==null)return false;
            for(File file:list)if(!before.contains(file.getName())&&status.getText().toString().contains(file.getAbsolutePath()))return true;
            return false;
        });
        BitmapFactory.Options opts=new BitmapFactory.Options();
        int count=0;
        for(File file:Objects.requireNonNull(dir.listFiles())){
            if(before.contains(file.getName()))continue;
            Bitmap decoded=BitmapFactory.decodeFile(file.getPath(),opts);
            assertNotNull(decoded);assertEquals(mime,opts.outMimeType);
            assertEquals(w,decoded.getWidth());assertEquals(height,decoded.getHeight());decoded.recycle();count++;
        }
        assertEquals(1,count);
    }
    @Test public void images()throws Exception{
        Uri u=j.sample("lab-image.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        ImageToolsActivity a=j.fromCard(ImageToolsActivity.class,"image",u);
        int w=a.bitmap.getWidth(),height=a.bitmap.getHeight();
        try{
            h.click(a,R.id.rotateImage);assertEquals(height,a.bitmap.getWidth());assertEquals(w,a.bitmap.getHeight());
            h.click(a,R.id.grayImage);
            int p=a.bitmap.getPixel(height/2,w/2);assertEquals(Color.red(p),Color.green(p),1);assertEquals(Color.green(p),Color.blue(p),1);
            output(a,R.id.saveJpeg,a.status,"Edited","image/jpeg",height,w);
            output(a,R.id.savePng,a.status,"Edited","image/png",height,w);
            output(a,R.id.cleanMetadata,a.status,"Edited","image/jpeg",height,w);
        }finally{j.close(a);}
        UniversalConverterActivity b=j.fromCard(UniversalConverterActivity.class,"universal_converter",null);
        try{
            h.select(b,R.id.pickConvertFile,null);assertNull(b.uri);
            h.select(b,R.id.pickConvertFile,u);assertEquals(u,b.uri);
            output(b,R.id.convertJpeg,b.status,"Converted","image/jpeg",w,height);
            output(b,R.id.convertPng,b.status,"Converted","image/png",w,height);
            output(b,R.id.convertWebp,b.status,"Converted","image/webp",w,height);
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    File selectedOutput(Activity page,int id,Uri input,String folder,TextView label,String suffix){
        File dir=new File(c.getExternalFilesDir(null),folder);
        Set<String> old=new HashSet<>();
        if(dir.list()!=null)Collections.addAll(old,dir.list());
        h.select(page,id,null);
        if(dir.list()!=null)for(String name:dir.list())assertTrue(old.contains(name));
        h.select(page,id,input);
        File[] hit={null};
        j.waitFor(folder,()->{
            File[] entries=dir.listFiles();
            if(entries==null)return false;
            for(File f:entries)if(!old.contains(f.getName())&&f.getName().endsWith(suffix)
                    &&label.getText().toString().contains(f.getName())){
                hit[0]=f;return true;
            }
            return false;
        });
        return hit[0];
    }
    @Test public void signedDocument()throws Exception{
        Uri source=j.sample("source159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,source);
        DigitalSignatureActivity a=j.fromCard(DigitalSignatureActivity.class,"digital_signature",null);
        try{
            h.click(a,R.id.verifySignature);
            assertEquals(a.getString(R.string.select_file_first),a.out.getText().toString());
            File sig=selectedOutput(a,R.id.pickSignFile,source,"Signatures",a.out,".sig");
            try{
                assertEquals(source,a.file);assertTrue(sig.length()>0);
                h.select(a,R.id.verifySignature,null);
                h.select(a,R.id.verifySignature,Uri.fromFile(sig));
                assertEquals(a.getString(R.string.signature_valid),a.out.getText().toString());
                assertEquals(sha,FileTypeUtils.sha256(c,source));
            }finally{assertTrue(sig.delete());}
        }finally{j.close(a);}
    }
    @Test public void batchPickers()throws Exception{
        Uri u=j.sample("batch159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        BatchImageCompressorActivity a=j.fromCard(BatchImageCompressorActivity.class,"batch_image_compressor",null);
        try{
            File f=selectedOutput(a,R.id.pickBatchImages,u,"Batch Compressed",a.status,".jpg");
            inspectJpeg(f,0);
        }finally{j.close(a);}
        BatchResizeActivity b=j.fromCard(BatchResizeActivity.class,"batch_resize",null);
        try{
            h.i.runOnMainSync(()->b.width.setText("32"));
            File f=selectedOutput(b,R.id.batchResizePick,u,"Batch Resize",b.status,".jpg");
            inspectJpeg(f,32);
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    void inspectJpeg(File file,int limit){
        try{
            BitmapFactory.Options options=new BitmapFactory.Options();
            Bitmap image=BitmapFactory.decodeFile(file.getPath(),options);
            assertNotNull(image);assertEquals("image/jpeg",options.outMimeType);
            if(limit>0)assertEquals(limit,image.getWidth());
            image.recycle();
        }finally{assertTrue(file.delete());}
    }
    @Test public void pdfPickers()throws Exception{
        Uri u=j.sample("pages159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        ImageToPdfActivity a=j.fromCard(ImageToPdfActivity.class,"image_to_pdf",null);
        File pdf;
        try{pdf=selectedOutput(a,R.id.imagePdfPick,u,"PDF Tools",a.status,".pdf");}
        finally{j.close(a);}
        try{
            Uri input=Uri.fromFile(pdf);
            assertEquals(1,PdfTools.pageCount(c,input));
            String hash=FileTypeUtils.sha256(c,input);
            PdfTextSearchActivity search=j.fromCard(PdfTextSearchActivity.class,"pdf_text_search",null);
            try{
                h.select(search,R.id.pickPdfSearch,null);assertNull(search.uri);
                h.select(search,R.id.pickPdfSearch,input);assertEquals(input,search.uri);
                assertEquals(search.getString(R.string.ready_pdf158),search.out.getText().toString());
            }finally{j.close(search);}
            PdfToImagesActivity b=j.fromCard(PdfToImagesActivity.class,"pdf_to_images",null);
            try{
                File dir=selectedOutput(b,R.id.pdfImagesPick,input,"PDF Images",b.status,"");
                File page=new File(dir,"page_001.png");
                assertEquals(1,Objects.requireNonNull(dir.list()).length);
                Bitmap bitmap=BitmapFactory.decodeFile(page.getPath());assertNotNull(bitmap);bitmap.recycle();
                assertTrue(page.delete());assertTrue(dir.delete());
            }finally{j.close(b);}
            assertEquals(hash,FileTypeUtils.sha256(c,input));
        }finally{assertTrue(pdf.delete());}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void subtitlePicker()throws Exception{
        Uri video=j.sample("subtitle159.mp4","video/mp4","lab.mp4");
        String sha=FileTypeUtils.sha256(c,video);
        File file=File.createTempFile("caption159",".srt",c.getCacheDir());
        try(PrintWriter w=new PrintWriter(file,"UTF-8")){w.println("1\n00:00:00,000 --> 00:00:01,900\nمرحبا");}
        SubtitleVideoActivity a=j.fromCard(SubtitleVideoActivity.class,"subtitle_video",video);
        try{
            h.select(a,R.id.pickSubtitle,null);assertTrue(a.cues.isEmpty());
            h.select(a,R.id.pickSubtitle,Uri.fromFile(file));
            j.waitFor("subtitle",()->a.cues.size()==1);
            assertEquals("مرحبا",a.cues.get(0).text);
        }finally{j.close(a);assertTrue(file.delete());}
        assertEquals(sha,FileTypeUtils.sha256(c,video));
    }
    @Test public void audioPicker()throws Exception{
        Uri video=j.sample("sound159.mp4","video/mp4","lab.mp4");
        String sha=FileTypeUtils.sha256(c,video);
        AudioExtractActivity a=j.fromCard(AudioExtractActivity.class,"audio_extract",null);
        try{
            File sound=selectedOutput(a,R.id.pickVideoForAudio,video,"Audio Toolbox",a.out,".m4a");
            android.media.MediaExtractor e=new android.media.MediaExtractor();
            try{
                e.setDataSource(sound.getPath());
                assertEquals(1,e.getTrackCount());e.selectTrack(0);
                assertTrue(e.getTrackFormat(0).getString(android.media.MediaFormat.KEY_MIME).startsWith("audio/"));
                assertTrue(e.getSampleSize()>0);
            }finally{e.release();assertTrue(sound.delete());}
        }finally{j.close(a);}
        assertEquals(sha,FileTypeUtils.sha256(c,video));
    }
    @Test public void mediaImport()throws Exception{
        String name=UUID.randomUUID()+".png";
        Uri u=j.sample(name,"image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        MediaVaultActivity a=j.fromCard(MediaVaultActivity.class,"media_vault",null);
        try{
            Set<String> before=new HashSet<>(Arrays.asList(Objects.requireNonNull(a.dir().list())));
            h.select(a,R.id.importMediaVault,null);
            assertEquals(before,new HashSet<>(Arrays.asList(Objects.requireNonNull(a.dir().list()))));
            h.select(a,R.id.importMediaVault,u);
            j.waitFor("decrypted media name",()->{
                for(int k=0;k<a.list.getChildCount();k++)
                    if(((TextView)a.list.getChildAt(k)).getText().toString().contains(name))return true;
                return false;
            });
            File[] created=a.dir().listFiles((dir,n)->n.endsWith(".nvy")&&!before.contains(n));
            assertNotNull(created);assertEquals(1,created.length);
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            assertEquals(name,VaultCrypto.reader().load(created[0],out)[0]);
            try(InputStream in=h.i.getContext().getAssets().open("test.png")){
                ByteArrayOutputStream expected=new ByteArrayOutputStream();
                byte[] buf=new byte[4096];int count;
                while((count=in.read(buf))!=-1)expected.write(buf,0,count);
                assertArrayEquals(expected.toByteArray(),out.toByteArray());
            }
            assertEquals(sha,FileTypeUtils.sha256(c,u));
            assertTrue(created[0].delete());
        }finally{j.close(a);}
    }
    @Test public void hubSelection()throws Exception{
        Uri source=j.sample("favorite159.png","image/png","test.png");
        SharedPreferences state=c.getSharedPreferences("file_hub",0);
        Set<String> favorites=FileHubStore.fav(c);
        String history=state.getString("recent",null);
        boolean hadFavorites=state.contains("fav");
        UniversalFileHubActivity a=j.fromCard(UniversalFileHubActivity.class,"universal_file_hub",null);
        try{
            Intent pick=tap(a,R.id.pickAnyFile);h.i.waitForIdleSync();
            assertNull(a.current);assertEquals(Intent.ACTION_OPEN_DOCUMENT,pick.getAction());
            assertEquals("*/*",pick.getType());assertTrue(pick.hasCategory(Intent.CATEGORY_OPENABLE));
            assertTrue((pick.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)!=0);
            Intent first=capture(()->a.onActivityResult(a.PICK,Activity.RESULT_OK,new Intent().setData(source)));
            assertEquals(source,first.getData());
            assertTrue(FileHubStore.recent(c).startsWith(source+"|"));
            Intent next=tap(a,R.id.openSafeFile);
            assertEquals(SafeOpenActivity.class.getName(),next.getComponent().getClassName());
            assertEquals(source,next.getData());
            h.click(a,R.id.favoriteCurrent);
            assertTrue(FileHubStore.fav(c).contains(source+"|"+FileTypeUtils.displayName(c,source)));
            h.click(a,R.id.favoriteCurrent);assertEquals(favorites,FileHubStore.fav(c));
        }finally{
            state.edit().putString("recent",history).putStringSet("fav",hadFavorites?favorites:null).apply();
            j.close(a);
        }
    }
    @Test public void filterControls(){
        ColorBackgroundRemoverActivity a=j.fromCard(ColorBackgroundRemoverActivity.class,"color_background_remover",null);
        try{
            h.i.runOnMainSync(()->{
                for(int threshold:new int[]{0,20}){
                    a.bmp=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888);
                    a.bmp.eraseColor(Color.BLACK);a.bmp.setPixel(3,3,Color.rgb(45,0,0));
                    a.tol.setProgress(threshold);
                    assertTrue(a.findViewById(R.id.bgRemove).performClick());
                    assertEquals(0,a.bmp.getPixel(0,0));
                    assertEquals(threshold==0?255:0,Color.alpha(a.bmp.getPixel(3,3)));
                }
            });
        }finally{j.close(a);}
        ImageProActivity b=j.fromCard(ImageProActivity.class,"image_pro",null);
        try{
            h.i.runOnMainSync(()->{
                b.bmp=Bitmap.createBitmap(16,16,Bitmap.Config.ARGB_8888);
                b.bmp.eraseColor(Color.rgb(40,40,40));b.bmp.setPixel(8,8,Color.rgb(60,60,60));
                assertTrue(b.findViewById(R.id.proSharpen).performClick());
                assertEquals(Color.rgb(140,140,140),b.bmp.getPixel(8,8));
                assertEquals(Color.rgb(40,40,40),b.bmp.getPixel(0,0));
            });
        }finally{j.close(b);}
        WatermarkActivity w=j.fromCard(WatermarkActivity.class,"watermark",null);
        try{
            h.i.runOnMainSync(()->{
                w.text.setText("LAB");
                int previous=0;
                for(int alpha:new int[]{20,100}){
                    w.bmp=Bitmap.createBitmap(240,120,Bitmap.Config.ARGB_8888);w.bmp.eraseColor(Color.BLACK);
                    w.alpha.setProgress(alpha);assertTrue(w.findViewById(R.id.watermarkApply).performClick());
                    int max=0;
                    for(int x=0;x<160;x++)for(int y=0;y<100;y++)max=Math.max(max,Color.red(w.bmp.getPixel(x,y)));
                    assertTrue(max>previous);assertTrue(max<=alpha+1);previous=max;
                }
            });
        }finally{j.close(w);}
    }
    @Test public void safetyActions(){
        SafetyHubActivity a=j.fromCard(SafetyHubActivity.class,"safety_hub",null);
        try{
            Intent report=send(tap(a,R.id.shareSafetyReport));
            assertEquals("text/plain",report.getType());
            assertTrue(report.getStringExtra(Intent.EXTRA_TEXT).startsWith(a.getString(R.string.report_header)));
            assertTrue(report.getStringExtra(Intent.EXTRA_TEXT).contains(a.getString(R.string.bank_no_access_short)));
        }finally{j.close(a);}
        LinkScannerActivity b=j.fromCard(LinkScannerActivity.class,"link_scanner",null);
        SharedPreferences prefs=c.getSharedPreferences("trusted_domains",0);
        boolean existed=prefs.contains("custom");Set<String> old=TrustedDomainStore.get(c);
        try{
            h.i.runOnMainSync(()->((android.widget.EditText)b.findViewById(R.id.linkInput)).setText("https://Verify159.invalid/test"));
            h.click(b,R.id.addTrustedButton);
            assertTrue(TrustedDomainStore.get(c).contains("verify159.invalid"));
            assertTrue(TrustedDomainStore.matches(c,"sub.verify159.invalid"));
            assertFalse(TrustedDomainStore.matches(c,"notverify159.invalid"));
        }finally{prefs.edit().putStringSet("custom",existed?old:null).apply();j.close(b);}
        ClipboardSafetyActivity d=j.fromCard(ClipboardSafetyActivity.class,"clipboard_safety",null);
        ClipboardManager cb=c.getSystemService(ClipboardManager.class);
        try{
            j.waitFor("clipboard focus",d::hasWindowFocus);
            h.i.runOnMainSync(cb::clearPrimaryClip);
            h.click(d,R.id.inspectClipboard);assertEquals(d.getString(R.string.clipboard_empty),d.out.getText().toString());
            h.i.runOnMainSync(()->cb.setPrimaryClip(ClipData.newPlainText("fixture","urgent bank OTP")));
            h.click(d,R.id.inspectClipboard);
            assertTrue(d.out.getText().toString().contains(d.getString(R.string.risk_score,90)));
        }finally{h.i.runOnMainSync(cb::clearPrimaryClip);j.close(d);}
    }
    @Test public void hashImport()throws Exception{
        SecurityCenterActivity a=j.fromCard(SecurityCenterActivity.class,"security_center",null);
        HashDatabase db=new HashDatabase(c);
        SharedPreferences prefs=c.getSharedPreferences("local_hash_db",0);
        boolean existed=prefs.contains("malicious_sha256");Set<String> old=db.all();
        File file=File.createTempFile("hash159",".txt",c.getCacheDir());
        String value="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        try{
            assertEquals(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS,tap(a,R.id.usageSettingsButton).getAction());
            try(PrintWriter w=new PrintWriter(file)){w.println(value);w.println("bad");w.println(value);}
            h.click(a,R.id.clearHashButton);assertEquals(0,db.size());
            h.select(a,R.id.importHashButton,null);assertEquals(0,db.size());
            h.select(a,R.id.importHashButton,Uri.fromFile(file));
            TextView label=a.findViewById(R.id.hashStatus);
            j.waitFor("hash count",()->a.getString(R.string.hash_db_status,1).contentEquals(label.getText()));
            assertEquals(Collections.singleton(value),db.all());
            h.click(a,R.id.clearHashButton);assertEquals(0,db.size());
            assertEquals(a.getString(R.string.hash_db_status,0),label.getText().toString());
        }finally{prefs.edit().putStringSet("malicious_sha256",existed?old:null).apply();j.close(a);assertTrue(file.delete());}
    }
    @Test public void backupActions()throws Exception{
        LocalBackupActivity a=j.fromCard(LocalBackupActivity.class,"local_backup",null);
        File backup=new File(c.getCacheDir(),UUID.randomUUID()+".nvb");
        File legacy=File.createTempFile("preview159",".json",c.getCacheDir());
        boolean had=a.prefs.contains("frequency"),old=a.prefs.getBoolean("frequency",false);
        try{
            j.waitFor("backup focus",a::hasWindowFocus);
            a.prefs.edit().putBoolean("frequency",true).apply();
            try(PrintWriter w=new PrintWriter(legacy)){w.println("{\"frequency\":false}");}
            h.select(a,R.id.legacyPrefs,null);
            h.select(a,R.id.legacyPrefs,Uri.fromFile(legacy));
            j.waitFor("legacy preview",()->(a.getString(R.string.legacy_note)+" · 1").contentEquals(a.status.getText()));
            assertTrue(a.prefs.getBoolean("frequency",false));
            Instrumentation.ActivityMonitor picker=new Instrumentation.ActivityMonitor(){
                @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                    assertEquals(Intent.ACTION_CREATE_DOCUMENT,intent.getAction());
                    assertEquals("application/octet-stream",intent.getType());
                    return new Instrumentation.ActivityResult(Activity.RESULT_OK,new Intent().setData(Uri.fromFile(backup)));
                }
            };
            h.i.addMonitor(picker);
            try{
                h.click(a,R.id.createBackup);
                h.dialogPositive();
                j.waitFor("saved settings",()->a.getString(R.string.export_ok).contentEquals(a.status.getText()));
            }finally{h.i.removeMonitor(picker);}
            byte[] encoded=java.nio.file.Files.readAllBytes(backup.toPath());
            assertEquals(Boolean.TRUE,BackupCodec.decode(encoded,VaultCrypto.existing("NEXVARY_SETTINGS_1")).get("frequency"));
            a.prefs.edit().putBoolean("frequency",false).apply();
            h.select(a,R.id.restorePrefs,null);assertFalse(a.prefs.getBoolean("frequency",true));
            h.select(a,R.id.restorePrefs,Uri.fromFile(backup));
            j.waitFor("restore preview",()->a.status.getText().toString().contains(a.getString(R.string.replace_prefs)));
            assertFalse(a.prefs.getBoolean("frequency",true));
            h.dialogPositive();
            j.waitFor("confirmed restore",()->a.prefs.getBoolean("frequency",false));
            assertArrayEquals(encoded,java.nio.file.Files.readAllBytes(backup.toPath()));
        }finally{
            if(had)a.prefs.edit().putBoolean("frequency",old).apply();else a.prefs.edit().remove("frequency").apply();
            j.close(a);legacy.delete();backup.delete();
        }
    }
}
