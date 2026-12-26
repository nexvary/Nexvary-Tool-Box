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

public class Actions159Test {
    final Evidence159Test fixture=new Evidence159Test();
    final Flow159Test h=fixture.h;
    final JourneyTest j=h.lab;
    final Context c=h.c;
    @Before public void setup(){j.setup();}
    @After public void cleanup(){j.cleanup();}
    File produced(String folder,TextView label,String prefix,Runnable operation){
        File dir=new File(c.getExternalFilesDir(null),folder);
        Set<String> previous=new HashSet<>();
        if(dir.list()!=null)Collections.addAll(previous,dir.list());
        operation.run();
        File[] found={null};
        j.waitFor(folder+" "+prefix,()->{
            File[] files=dir.listFiles();if(files==null)return false;
            for(File f:files)if(!previous.contains(f.getName())&&f.getName().startsWith(prefix)
                    &&label.getText().toString().contains(f.getAbsolutePath())){
                found[0]=f;return true;
            }
            return false;
        });
        return found[0];
    }
    @Test public void archives()throws Exception{
        String name=UUID.randomUUID()+".png";
        Uri u=j.sample(name,"image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        SecureArchiveActivity a=j.fromCard(SecureArchiveActivity.class,"secure_archive",null);
        try{
            File encrypted=fixture.selectedOutput(a,R.id.createSecureArchive,u,"Secure Archives",a.status,".nva");
            File dir=fixture.selectedOutput(a,R.id.restoreSecureArchive,Uri.fromFile(encrypted),"Secure Archive Restored",a.status,"");
            File restored=new File(dir,name);
            assertEquals(sha,FileTypeUtils.sha256(c,Uri.fromFile(restored)));
            assertTrue(restored.delete());assertTrue(dir.delete());assertTrue(encrypted.delete());
        }finally{j.close(a);}
        File zip=File.createTempFile("lab159",".zip",c.getCacheDir());
        try(java.util.zip.ZipOutputStream out=new java.util.zip.ZipOutputStream(new FileOutputStream(zip))){
            out.putNextEntry(new java.util.zip.ZipEntry(name));
            try(InputStream in=c.getContentResolver().openInputStream(u)){ArchiveIO.copy(in,out,ArchiveIO.LIMIT);}
            out.closeEntry();
        }
        Uri archive=j.sample("fixture159.zip","application/zip","sample.docx");
        try(OutputStream stream=c.getContentResolver().openOutputStream(archive,"wt")){
            java.nio.file.Files.copy(zip.toPath(),stream);
        }
        ZipManagerActivity b=j.fromCard(ZipManagerActivity.class,"zip_manager",archive);
        try{
            File dir=produced("Extracted",b.status,"",()->h.click(b,R.id.extractZip));
            File restored=new File(dir,name);
            assertEquals(sha,FileTypeUtils.sha256(c,Uri.fromFile(restored)));
            assertTrue(restored.delete());assertTrue(dir.delete());
        }finally{j.close(b);assertTrue(zip.delete());}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
    }
    @Test public void pageOutputs()throws Exception{
        Uri u=j.sample("page159.pdf","application/pdf","1.pdf");
        String sha=FileTypeUtils.sha256(c,u);
        PdfToolsActivity a=j.fromCard(PdfToolsActivity.class,"pdf_tools",u);
        try{
            h.i.runOnMainSync(()->a.page.setText("1"));
            File f=produced("PDF Tools",a.status,"page_1_",()->h.click(a,R.id.exportPdfPage));
            assertEquals(1,PdfTools.pageCount(c,Uri.fromFile(f)));assertTrue(f.delete());
        }finally{j.close(a);}
        PdfStampActivity b=j.fromCard(PdfStampActivity.class,"pdf_stamp",u);
        try{
            h.i.runOnMainSync(()->b.text.setText("LAB159"));
            File f=produced("PDF Tools",b.status,"stamp-",()->h.click(b,R.id.applyStamp));
            assertEquals(1,PdfTools.pageCount(c,Uri.fromFile(f)));
            assertNotEquals(sha,FileTypeUtils.sha256(c,Uri.fromFile(f)));assertTrue(f.delete());
        }finally{j.close(b);}
        assertEquals(sha,FileTypeUtils.sha256(c,u));
        File text=File.createTempFile("input159",".txt",c.getCacheDir());
        try(PrintWriter w=new PrintWriter(text)){w.println("Nexvary 159");}
        UniversalConverterActivity d=j.fromCard(UniversalConverterActivity.class,"universal_converter",null);
        try{
            h.select(d,R.id.pickConvertFile,Uri.fromFile(text));
            File f=produced("Converted",d.status,"text_",()->{h.click(d,R.id.convertTextPdf);h.dialogPositive();});
            assertEquals(1,PdfTools.pageCount(c,Uri.fromFile(f)));assertTrue(f.delete());
        }finally{j.close(d);assertTrue(text.delete());}
    }
    @Test public void mediaSources()throws Exception{
        Uri video=j.sample("frame159.mp4","video/mp4","lab.mp4");
        String hash=FileTypeUtils.sha256(c,video);
        VideoFrameActivity a=j.fromCard(VideoFrameActivity.class,"video_frame",video);
        try{
            h.i.runOnMainSync(()->a.sec.setText("0"));
            fixture.inspectJpeg(produced("Frames",a.status,"frame_",()->h.click(a,R.id.extractFrame)),0);
        }finally{j.close(a);}
        assertEquals(hash,FileTypeUtils.sha256(c,video));
        Uri photo=j.sample("photo159.jpg","image/jpeg","camera4000.jpg");
        String before=FileTypeUtils.sha256(c,photo);
        MetadataEditorActivity b=j.fromCard(MetadataEditorActivity.class,"metadata_editor",null);
        try{
            h.select(b,R.id.pickMetadataImage,null);assertNull(b.uri);
            h.select(b,R.id.pickMetadataImage,photo);
            j.waitFor("EXIF",()->photo.equals(b.uri)&&!b.getString(R.string.working).contentEquals(b.out.getText()));
        }finally{j.close(b);}
        assertEquals(before,FileTypeUtils.sha256(c,photo));
        DocumentScannerActivity d=j.fromCard(DocumentScannerActivity.class,"document_scanner",null);
        Intent camera=fixture.tap(d,R.id.captureDocument);
        assertEquals(android.provider.MediaStore.ACTION_IMAGE_CAPTURE,camera.getAction());
        Uri output=camera.getParcelableExtra(android.provider.MediaStore.EXTRA_OUTPUT);
        assertNotNull(output);assertTrue((camera.getFlags()&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=0);
        j.waitFor("cancel camera",d::isDestroyed);
        try(android.database.Cursor r=c.getContentResolver().query(output,null,null,null,null)){
            assertTrue(r==null||r.getCount()==0);
        }
    }
    @Test public void localReview()throws Exception{
        VirusScanActivity v=j.fromCard(VirusScanActivity.class,"virus_scan",null);
        try{
            android.widget.LinearLayout results=v.findViewById(R.id.virusResults);
            h.select(v,R.id.virusScanButton,null);assertEquals(0,results.getChildCount());
            h.select(v,R.id.virusScanButton,Uri.fromFile(new File(c.getApplicationInfo().sourceDir)));
            j.waitFor("local APK report",()->results.getChildCount()==1);
        }finally{j.close(v);}
        SecurityCenterActivity a=j.fromCard(SecurityCenterActivity.class,"security_center",null);
        try{
            TextView result=a.findViewById(R.id.securitySummary);
            h.click(a,R.id.scanInstalledAppsButton);
            j.waitFor("visible summary",()->a.findViewById(R.id.scanInstalledAppsButton).isEnabled()
                &&result.length()>0&&!a.getString(R.string.security_scanning_apps).contentEquals(result.getText()));
        }finally{j.close(a);}
        ScamShieldActivity b=j.fromCard(ScamShieldActivity.class,"scam_shield",null);
        try{
            TextView score=b.findViewById(R.id.scamScore);
            j.waitFor("first score",()->score.length()>0&&!b.getString(R.string.working).contentEquals(score.getText()));
            h.i.waitForIdleSync();h.i.runOnMainSync(()->{score.setText("");assertTrue(b.findViewById(R.id.scanScamButton).performClick());});
            j.waitFor("refresh score",()->score.length()>0&&!b.getString(R.string.working).contentEquals(score.getText()));
            assertNotEquals(b.getString(R.string.open_failed),score.getText().toString());
        }finally{j.close(b);}
    }
    @Test public void mergePicker()throws Exception{
        Uri pdf=j.sample("merge159.pdf","application/pdf","1.pdf");
        String hash=FileTypeUtils.sha256(c,pdf);
        SessionGuard.unlocked=true;
        PdfToolsActivity page=(PdfToolsActivity)h.i.startActivitySync(new Intent(c,PdfToolsActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("merge",true));
        try{
            Intent request=fixture.tap(page,R.id.mergePdfs);
            assertEquals("application/pdf",request.getType());assertTrue(request.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE,false));
            h.i.waitForIdleSync();
            ClipData pair=ClipData.newRawUri("pages",pdf);pair.addItem(new ClipData.Item(pdf));
            Intent chosen=new Intent();chosen.setClipData(pair);
            File result=produced("PDF Tools",page.status,"merged_",()->h.i.runOnMainSync(()->
                page.onActivityResult(page.PICK_MERGE,Activity.RESULT_OK,chosen)));
            assertEquals(2,PdfTools.pageCount(c,Uri.fromFile(result)));assertTrue(result.delete());
        }finally{j.close(page);}
        assertEquals(hash,FileTypeUtils.sha256(c,pdf));
    }
    void cancelModal(Activity a){
        j.waitFor("dialog",()->!a.hasWindowFocus());
        h.dialogNegative();
        j.waitFor("cancelled",a::hasWindowFocus);
    }
    @Test public void scopeAndSelection()throws Exception{
        ScanResult saved=ScanStore.latest;boolean completed=ScanStore.completed;
        long time=ScanStore.completedAt;String note=ScanStore.accessNote;
        try{
            MainActivity a=j.fromCard(MainActivity.class,"main",null);
            try{
                j.waitFor("scan focus",a::hasWindowFocus);
                h.click(a,R.id.scanButton);
                cancelModal(a);assertSame(saved,ScanStore.latest);
                h.select(a,R.id.folderScanButton,null,Intent.ACTION_OPEN_DOCUMENT_TREE);
                assertSame(saved,ScanStore.latest);
                StorageGrantTest grant=new StorageGrantTest();
                grant.change("grant");
                try{
                    h.select(a,R.id.folderScanButton,grant.tree,Intent.ACTION_OPEN_DOCUMENT_TREE);
                    j.waitFor("folder result",()->ScanStore.latest!=saved&&ScanStore.completed&&a.findViewById(R.id.scanButton).isEnabled());
                    assertEquals(a.getString(R.string.folder_scan_access),ScanStore.accessNote);
                }finally{grant.change("revoke");}
            }finally{j.close(a);}
            Uri u=j.sample("selected159.png","image/png","test.png");
            String sha=FileTypeUtils.sha256(c,u);
            ScanStore.latest=new ScanResult();
            MediaItem item=new MediaItem(u,"selected159.png",10,0,"image/png","");
            item.selected=false;ScanStore.latest.all.add(item);
            DetailsActivity d=j.open(DetailsActivity.class,null);
            try{
                j.waitFor("details focus",d::hasWindowFocus);
                h.click(d,R.id.selectAllButton);assertTrue(item.selected);
                h.click(d,R.id.deleteButton);cancelModal(d);
                assertEquals(sha,FileTypeUtils.sha256(c,u));
            }finally{j.close(d);}
        }finally{
            ScanStore.latest=saved;ScanStore.completed=completed;ScanStore.completedAt=time;ScanStore.accessNote=note;
        }
    }
    @Test public void localeMenu(){
        j.language("en");
        AllInOneHubActivity a=j.open(AllInOneHubActivity.class,null);
        h.click(a,R.id.options);
        AllInOneHubActivity recreated=j.follow(AllInOneHubActivity.class,()->{
            android.view.ViewGroup box=(android.view.ViewGroup)a.options.findViewById(R.id.hubExit).getParent();
            assertTrue(box.getChildAt(1).performClick());
        });
        try{
            assertEquals("ar",c.getSharedPreferences("file_hub",0).getString("ui_language",""));
            assertEquals("ar",recreated.getResources().getConfiguration().getLocales().get(0).getLanguage());
        }finally{j.close(recreated);}
    }
    @Test public void unconfiguredLock(){
        SessionGuard.unlocked=false;
        LockActivity a=(LockActivity)h.i.startActivitySync(new Intent(c,LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try{
            j.waitFor("lock focus",a::hasWindowFocus);
            assertEquals(android.view.View.GONE,a.findViewById(R.id.lockForgot).getVisibility());
            h.click(a,R.id.lockPrimary);
            assertEquals(a.getString(R.string.pin_rules),((TextView)a.findViewById(R.id.lockStatus)).getText().toString());
            assertFalse(PasscodeStore.configured(c));assertFalse(SessionGuard.unlocked);
        }finally{h.i.runOnMainSync(a::finish);}
    }
    @Test public void informationScreens()throws Exception{
        Uri video=j.sample("info159.mp4","video/mp4","lab.mp4");
        MediaInfoActivity media=j.fromCard(MediaInfoActivity.class,"media_info",video);
        try{
            String s=media.out.getText().toString();
            assertTrue(s.contains("Width: 160"));assertTrue(s.contains("Height: 96"));
            assertTrue(s.contains(FileTypeUtils.displayName(c,video)));
        }finally{j.close(media);}
        Uri u=j.sample("check159.png","image/png","test.png");
        String sha=FileTypeUtils.sha256(c,u);
        FileIntegrityActivity check=j.fromCard(FileIntegrityActivity.class,"file_integrity",u);
        try{
            j.waitFor("digest",()->check.out.getText().toString().contains(sha));
            assertTrue(check.out.getText().toString().contains(check.getString(R.string.extension_consistent)));
        }finally{j.close(check);}
        ScamAcademyActivity academy=j.fromCard(ScamAcademyActivity.class,"scam_academy",null);
        try{
            int index=0;
            for(ScamScenarioEngine.Scenario lesson:ScamScenarioEngine.all()){
                String row=((TextView)academy.list.getChildAt(index++)).getText().toString();
                assertTrue(row.contains(lesson.title));assertTrue(row.contains(lesson.action));
            }
            assertTrue(index>0);assertEquals(index,academy.list.getChildCount());
        }finally{j.close(academy);}
    }
}
