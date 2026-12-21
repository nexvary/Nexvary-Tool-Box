package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.os.Bundle;
public class NexvaryApp extends Application implements Application.ActivityLifecycleCallbacks{
 private long stoppedAt;private int started=0;private final Handler h=new Handler(Looper.getMainLooper());private final Runnable lock=()->{if(started==0)SessionGuard.unlocked=false;};
 @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(this);long cutoff=System.currentTimeMillis()-2000;
    new Thread(()->sweep(cutoff),"temporary-cleanup").start();
 }
 void sweep(long cutoff){
    cleanup(getCacheDir(),cutoff);cleanup(new java.io.File(getCacheDir(),"secure_archive"),cutoff);cleanup(new java.io.File(getFilesDir(),"vault"),cutoff);cleanup(new java.io.File(getFilesDir(),"media_vault"),cutoff);
    java.io.File external=getExternalFilesDir(null);
    if(external!=null)for(String folder:new String[]{"Image Pro","Edited","Metadata Edited","Frames","Audio Toolbox","Secure Archives","Secure Archive Restored","Extracted","Batch Compressed","Batch Resize","Converted","PDF Tools","QR"}){
        java.io.File dir=new java.io.File(external,folder);
        if(java.nio.file.Files.isSymbolicLink(dir.toPath()))continue;
        java.io.File[] children=dir.listFiles();
        if(children!=null)for(java.io.File f:children){
            if(f.lastModified()<cutoff&&f.getName().matches("[.]nv-stage-[0-9]+|(?:mux|image|pdf|qr|vault|text)-[0-9]+[.]part"))ArchiveIO.discard(f);
        }
    }
 }
 private void cleanup(java.io.File d,long cutoff){java.io.File[] fs=d.listFiles();if(fs!=null)for(java.io.File f:fs)if(f.lastModified()<cutoff&&f.getName().matches("payload[.]zip|(?:restore_|in_)[0-9]+[.](?:zip|nva)|(?:vault-|nv-|mux-).+[.]part|nexvary_scan_[0-9]+[.]apk"))f.delete();}
 @Override public void onActivityStarted(Activity a){if(started==0&&stoppedAt>0&&SystemClock.elapsedRealtime()-stoppedAt>=30000)SessionGuard.unlocked=false;started++;h.removeCallbacks(lock);}
 @Override public void onActivityStopped(Activity a){started=Math.max(0,started-1);if(started==0){stoppedAt=SystemClock.elapsedRealtime();h.postDelayed(lock,30000);}}
 @Override public void onActivityCreated(Activity a,Bundle b){}@Override public void onActivityResumed(Activity a){}@Override public void onActivityPaused(Activity a){}@Override public void onActivitySaveInstanceState(Activity a,Bundle b){}@Override public void onActivityDestroyed(Activity a){}
}