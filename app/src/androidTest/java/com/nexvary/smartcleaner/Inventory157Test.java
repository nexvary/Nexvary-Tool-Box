package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Separate runtime attachment/dispatch evidence from assertions on processing results. */
public class Inventory157Test {
    final JourneyTest lab=new JourneyTest();
    final Instrumentation i=lab.test;
    final Context c=lab.c;
    final Map<String,Uri> samples=new HashMap<>();
    static final class Capture extends Instrumentation.ActivityMonitor {
        Intent last;
        @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
            last=intent;
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        }
    }
    @Before public void setup()throws Exception{
        lab.setup();
        samples.put("pdf",lab.sample("audit.pdf","application/pdf","1.pdf"));
        samples.put("audio",lab.sample("audit.m4a","audio/mp4","tone.m4a"));
        samples.put("video",lab.sample("audit.mp4","video/mp4","lab.mp4"));
        samples.put("image",lab.sample("audit.png","image/png","test.png"));
        samples.put("zip",lab.sample("audit.zip","application/zip","sample.docx"));
    }
    @After public void close(){lab.cleanup();}
    Uri input(String activity){
        if(activity.matches("Pdf(Reader|Stamp|Tools)Activity"))return samples.get("pdf");
        if(activity.matches("Image(Preview|Tools)Activity"))return samples.get("image");
        if(activity.matches("Audio(Trim|Convert|Player)Activity"))return samples.get("audio");
        if(activity.matches("(SubtitleVideo|VideoFrame)Activity"))return samples.get("video");
        if(activity.equals("ZipManagerActivity"))return samples.get("zip");
        if(activity.matches("(SafeOpen|SecureShare)Activity"))return samples.get("pdf");
        return null;
    }
    boolean dispatch(String id){
        return id.matches("about.*|openAccessibility|openOverlay|openInstallSources|usageAccessButton|usageSettingsButton|accessibilitySettings|overlaySettings|linkScannerButton|pickAnyFile|pick(Left|Right)Folder|pickFile[AB]|pickVideoForAudio|pickBarcodeImage|pickBatchImages|batchResizePick|.*Pick|pickEpubSearch|vaultImport|proPick|restorePrefs|legacyPrefs|importMediaVault|pickMetadataImage|pickPdfSearch|mergePdfs|createSecureArchive|restoreSecureArchive|pickSubtitle|pickConvertFile|pickSignFile|pickFolderOrganizer|pickFolderDuplicates|importHashButton|refreshSnapshot|shareSafetyReport|shareSnapshot|shareAfterCheck|safeSessionChecklist");
    }
    @Test public void controls()throws Exception{
        int count=0;
        try(BufferedReader r=new BufferedReader(new InputStreamReader(i.getContext().getAssets().open("controls157.tsv")));
            PrintWriter out=new PrintWriter(c.openFileOutput("inventory157.tsv",0))){
            for(String row;(row=r.readLine())!=null;){
                String[] columns=row.split("\t");
                String screen=columns[0];
                Class<? extends Activity> type=Class.forName("com.nexvary.smartcleaner."+screen).asSubclass(Activity.class);
                Activity a=lab.open(type,input(screen));
                Capture monitor=new Capture();i.addMonitor(monitor);
                try{
                    for(String id:columns[1].split(",")){
                        int key=R.id.class.getField(id).getInt(null);
                        i.runOnMainSync(()->{
                            View view=a.findViewById(key);
                            String status="MISSING";
                            if(view!=null){
                                status=view.isShown()?"visible":"attached-hidden";
                                if(view.isShown()&&view.isEnabled()&&dispatch(id)){
                                    monitor.last=null;
                                    if(view.performClick()){
                                        Intent x=monitor.last;
                                        status=x==null?"activated":x.getComponent()!=null?"internal "+x.getComponent().getShortClassName():"intent "+x.getAction();
                                        if(screen.equals("AboutActivity")){
                                            assertNotNull(x);assertEquals(Intent.ACTION_VIEW,x.getAction());
                                            String uri=x.getDataString();
                                            if(id.equals("aboutWebsite"))assertEquals("https://nexvary.com/",uri);
                                            if(id.equals("aboutX"))assertEquals("https://x.com/Nexvary",uri);
                                        }
                                    }
                                }
                            }
                            out.println(screen+"."+id+"\t"+status);out.flush();
                        });
                        count++;
                    }
                }finally{
                    i.removeMonitor(monitor);i.runOnMainSync(a::finish);i.waitForIdleSync();
                }
            }
            assertEquals(158,count);
        }
    }
    @Test public void routeSelectedContent()throws Exception{
        UniversalFileHubActivity a=lab.open(UniversalFileHubActivity.class,null);
        Capture monitor=new Capture();i.addMonitor(monitor);
        try{
            String[] ext={"pdf","epub","docx","txt","zip","mp4","m4a","png"};
            String[] target={"PdfReader","EpubReader","OfficeReader","TextReader","ZipManager","VideoPlayer","AudioPlayer","ImagePreview"};
            for(int k=0;k<ext.length;k++){
                Uri u=lab.sample("route."+ext[k],"application/octet-stream","1.pdf");
                monitor.last=null;i.runOnMainSync(()->UniversalFileRouter.open(a,u));
                assertNotNull(monitor.last);assertEquals(u,monitor.last.getData());
                assertEquals("com.nexvary.smartcleaner."+target[k]+"Activity",monitor.last.getComponent().getClassName());
                assertEquals(1,monitor.last.getFlags()&3);
            }
        }finally{i.removeMonitor(monitor);lab.close(a);}
    }
}
