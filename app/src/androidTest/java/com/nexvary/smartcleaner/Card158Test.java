package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.OutputStream;
import java.util.*;
import java.util.zip.*;
import org.junit.*;
import static org.junit.Assert.*;

/** All registered cards, real activities. Synthetic content only at the external picker boundary. */
public class Card158Test {
    final JourneyTest lab=new JourneyTest();
    final Instrumentation i=lab.test;
    final Map<String,Uri> samples=new HashMap<>();
    AllInOneHubActivity hub;
    @Before public void prepare()throws Exception{
        lab.setup();
        samples.put("pdf",lab.sample("card158.pdf","application/pdf","1.pdf"));
        samples.put("image",lab.sample("card158.png","image/png","test.png"));
        samples.put("video",lab.sample("card158.mp4","video/mp4","lab.mp4"));
        samples.put("audio",lab.sample("card158.m4a","audio/mp4","tone.m4a"));
        samples.put("zip",lab.sample("card158.zip","application/zip","sample.docx"));
        samples.put("office",lab.sample("card158.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document","sample.docx"));
        samples.put("text",lab.sample("card158.txt","text/plain","1.pdf"));
        try(OutputStream out=lab.c.getContentResolver().openOutputStream(samples.get("text"),"wt")){
            out.write("NEXVARY 158 مرحبا".getBytes("UTF-8"));
        }
        samples.put("epub",lab.sample("card158.epub","application/epub+zip","sample.docx"));
        try(ZipOutputStream out=new ZipOutputStream(lab.c.getContentResolver().openOutputStream(samples.get("epub"),"wt"))){
            out.putNextEntry(new ZipEntry("chapter.xhtml"));
            out.write("<p>NEXVARY 158 مرحبا</p>".getBytes("UTF-8"));out.closeEntry();
        }
        hub=lab.open(AllInOneHubActivity.class,null);
    }
    @After public void close(){
        if(hub!=null)i.runOnMainSync(hub::finish);
        lab.cleanup();
    }
    Class<? extends Activity> destination(ToolRegistry.Tool t)throws Exception{
        if(t.id.equals("image"))return ImageToolsActivity.class;
        if(t.id.equals("epub"))return EpubReaderActivity.class;
        return Class.forName(t.target.getName().replace("PickerActivity","Activity")).asSubclass(Activity.class);
    }
    Uri input(ToolRegistry.Tool t){
        switch(t.id){
            case "office_reader":return samples.get("office");
            case "zip_manager":return samples.get("zip");
            case "text_reader":return samples.get("text");
            case "epub":return samples.get("epub");
            case "image":case "image_preview":return samples.get("image");
            case "media_info":case "audio_trim":case "audio_convert":case "audio_player":return samples.get("audio");
            case "video_frame":case "video_player":case "subtitle_video":return samples.get("video");
            default:return samples.get("pdf");
        }
    }
    @Test public void everyCard()throws Exception{ exercise(false); }
    @Test public void viaSearch()throws Exception{ exercise(true); }
    void exercise(boolean search)throws Exception{
        Set<String> opened=new HashSet<>();
        for(ToolRegistry.Tool t:ToolRegistry.ALL){
            SessionGuard.unlocked=true;
            Uri u=input(t);
            lab.waitFor(t.id+" focus",hub::hasWindowFocus);
            Instrumentation.ActivityMonitor picker=new Instrumentation.ActivityMonitor(){
                @Override public Instrumentation.ActivityResult onStartActivity(Intent request){
                    if(!Intent.ACTION_OPEN_DOCUMENT.equals(request.getAction()))return null;
                    if(t.id.equals("universal_file_hub"))return new Instrumentation.ActivityResult(0,null);
                    Intent data=new Intent().setData(u);
                    if(t.id.equals("pdf_merge")){
                        ClipData pair=ClipData.newRawUri("pair",u);pair.addItem(new ClipData.Item(u));data.setClipData(pair);
                    }
                    return new Instrumentation.ActivityResult(Activity.RESULT_OK,data);
                }
            };
            i.addMonitor(picker);
            try{
                Activity page=lab.follow(destination(t),()->{
                    if(search){
                        EditText query=hub.findViewById(R.id.toolSearch);
                        query.setText(t.en);
                        assertNotNull(t.id,hub.findViewById(R.id.toolResults).findViewWithTag(t.id));
                        query.setText(t.ar);
                    }else hub.select(t.tab);
                    View v=hub.findViewById(R.id.toolResults).findViewWithTag(t.id);
                    assertNotNull(t.id,v);assertTrue(t.id,v.performClick());
                });
                i.runOnMainSync(()->{
                    assertFalse(t.id,page.isFinishing());
                    assertNotNull(t.id,page.findViewById(android.R.id.content));
                    if(!t.mime.isEmpty()||t.target.getSimpleName().endsWith("PickerActivity"))
                        assertEquals(t.id,u,page.getIntent().getData());
                    page.finish();
                });
                lab.waitFor(t.id+" destroyed",page::isDestroyed);
                assertTrue(opened.add(t.id));
                Bundle b=new Bundle();b.putString(search?"search159":"card158",t.id+" "+page.getClass().getSimpleName());i.sendStatus(2,b);
            }finally{i.removeMonitor(picker);}
        }
        assertEquals(71,opened.size());
    }
}
