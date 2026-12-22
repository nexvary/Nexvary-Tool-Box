package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.widget.TextView;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Audio159Test {
    final Flow159Test h=new Flow159Test();
    Uri source;
    String sha;
    File folder;
    @Before public void prepare()throws Exception{
        h.setup();
        source=h.lab.sample("lab159.m4a","audio/mp4","tone.m4a");
        sha=FileTypeUtils.sha256(h.c,source);
        folder=new File(h.c.getExternalFilesDir(null),"Audio Toolbox");
    }
    @After public void done()throws Exception{
        try{assertEquals(sha,FileTypeUtils.sha256(h.c,source));}
        finally{h.finish();}
    }
    <T extends Activity> T open(Class<T> type,String id,Uri u){
        Instrumentation.ActivityMonitor picker=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent request){
                if(!Intent.ACTION_OPEN_DOCUMENT.equals(request.getAction()))return null;
                return new Instrumentation.ActivityResult(Activity.RESULT_OK,new Intent().setData(u));
            }
        };
        h.i.addMonitor(picker);
        try{return h.flow.card(type,id);}
        finally{h.i.removeMonitor(picker);}
    }
    Set<File> outputs(){
        File[] all=folder.listFiles();
        return all==null?new HashSet<>():new HashSet<>(Arrays.asList(all));
    }
    void await(TextView status){
        h.lab.waitFor("finished",()->!status.getContext().getString(R.string.working).contentEquals(status.getText()));
    }
    void verify(Set<File> old,TextView status,long duration)throws Exception{
        await(status);
        Set<File> files=outputs();files.removeAll(old);assertEquals(1,files.size());
        File f=files.iterator().next();
        assertTrue(f.getName().endsWith(".m4a"));
        assertTrue(status.getText().toString().contains(f.getAbsolutePath()));
        MediaExtractor reader=new MediaExtractor();
        try{
            reader.setDataSource(f.getPath());
            assertEquals(1,reader.getTrackCount());reader.selectTrack(0);
            assertEquals(MediaFormat.MIMETYPE_AUDIO_AAC,reader.getTrackFormat(0).getString(MediaFormat.KEY_MIME));
            long last=-1;
            do{
                assertTrue(reader.getSampleSize()>0);
                assertTrue(reader.getSampleTime()>last);
                last=reader.getSampleTime();
            }while(reader.advance());
            assertEquals(duration,last,120000);
        }finally{reader.release();}
    }
    @Test public void trim()throws Exception{
        Set<File> old=outputs();
        AudioTrimActivity a=open(AudioTrimActivity.class,"audio_trim",source);
        try{
            h.i.runOnMainSync(()->{a.startSec.setText("1");a.endSec.setText("0");});
            h.click(a,R.id.runTrim);await(a.status);assertEquals(old,outputs());
            h.i.runOnMainSync(()->{a.startSec.setText("0.5");a.endSec.setText("1.5");});
            h.click(a,R.id.runTrim);verify(old,a.status,1000000);
        }finally{h.lab.close(a);}
    }
    @Test public void remux()throws Exception{
        Set<File> old=outputs();
        Uri invalid=h.lab.sample("bad.m4a","audio/mp4","sample.docx");
        AudioConvertActivity a=open(AudioConvertActivity.class,"audio_convert",invalid);
        try{h.click(a,R.id.remuxM4a);await(a.status);assertEquals(old,outputs());}
        finally{h.lab.close(a);}
        AudioConvertActivity b=open(AudioConvertActivity.class,"audio_convert",source);
        try{h.click(b,R.id.remuxM4a);verify(old,b.status,2000000);}
        finally{h.lab.close(b);}
    }
    @Test public void play(){
        AudioPlayerActivity a=open(AudioPlayerActivity.class,"audio_player",source);
        try{
            assertNotNull(a.mp);
            assertEquals(2000,a.mp.getDuration(),120);
            h.click(a,R.id.audioPlay);
            h.lab.waitFor("playing",()->a.mp.isPlaying()&&a.mp.getCurrentPosition()>0);
            h.click(a,R.id.audioPlay);assertFalse(a.mp.isPlaying());
            h.click(a,R.id.audioPlay);
            h.click(a,R.id.audioStop);
            h.lab.waitFor("stopped",()->!a.mp.isPlaying()&&a.mp.getCurrentPosition()<100);
        }finally{h.lab.close(a);}
    }
}
