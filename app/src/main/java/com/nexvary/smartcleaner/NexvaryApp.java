package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.os.Bundle;
public class NexvaryApp extends Application implements Application.ActivityLifecycleCallbacks{
 private static final java.util.regex.Pattern PRIVATE_STAGE=java.util.regex.Pattern.compile("payload[.]zip|(?:restore_|in_)[0-9]+[.](?:zip|nva)|(?:vault-|nv-|mux-).+[.]part|nexvary_scan_[0-9]+[.]apk");
 private final SessionGuard session = new SessionGuard();
 private final Handler h = new Handler(Looper.getMainLooper());
 private final Runnable lock = () -> session.check(SystemClock.elapsedRealtime());
 @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);
    // Start asynchronous preference reads before attaching the first activity.
    getSharedPreferences("file_hub",MODE_PRIVATE);
    getSharedPreferences("nexvary_lock",MODE_PRIVATE);
    com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(this);long cutoff=System.currentTimeMillis()-java.util.concurrent.TimeUnit.DAYS.toMillis(1);
    new Thread(()->{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);sweep(cutoff);},"temporary-cleanup").start();
 }
 void sweep(long cutoff){
    cleanup(new java.io.File(getCacheDir(),"batch164"),cutoff);
    cleanup(getCacheDir(),cutoff);cleanup(new java.io.File(getCacheDir(),"secure_archive"),cutoff);VaultStages.sweep(new java.io.File(getFilesDir(),"vault"),cutoff);VaultStages.sweep(new java.io.File(getFilesDir(),"media_vault"),cutoff);
    // External output directories can also contain imported files. Only the
    // operation that created a stage can prove its ownership there.
 }
 private void cleanup(java.io.File dir,long cutoff){
    if(java.nio.file.Files.isSymbolicLink(dir.toPath()))return;
    java.io.File[] files=dir.listFiles();
    if(files==null)return;
    for(java.io.File f:files){
        long modified=f.lastModified();
        boolean batch="batch164".equals(dir.getName()) &&
                f.getName().matches("(?:[a-f0-9-]{36}[.](?:jpg|png|webp)|image-[0-9]+[.]part)");
        if(modified>0 && modified<cutoff && (batch || PRIVATE_STAGE.matcher(f.getName()).matches())
                && java.nio.file.Files.isRegularFile(f.toPath(),java.nio.file.LinkOption.NOFOLLOW_LINKS)){
            f.delete();
        }
    }
 }
 // API 29+. Check elapsedRealtime before onStart, including after device sleep.
 @Override public void onActivityPreStarted(Activity a){
    h.removeCallbacks(lock);
    session.start(SystemClock.elapsedRealtime());
    if(a instanceof BaseActivity && !SessionGuard.unlocked)
        a.getWindow().getDecorView().setVisibility(android.view.View.INVISIBLE);
 }
 @Override public void onActivityStarted(Activity a){}
 @Override public void onActivityStopped(Activity a){
    int seconds=getSharedPreferences("nexvary_lock",MODE_PRIVATE)
        .getInt(SessionGuard.TIMEOUT,SessionGuard.LEGACY_SECONDS);
    long delay=session.stop(SystemClock.elapsedRealtime(),a.isChangingConfigurations(),seconds);
    if(delay>0)h.postDelayed(lock,delay);
 }
 @Override public void onActivityCreated(Activity a,Bundle b){}@Override public void onActivityResumed(Activity a){}@Override public void onActivityPaused(Activity a){}@Override public void onActivitySaveInstanceState(Activity a,Bundle b){}@Override public void onActivityDestroyed(Activity a){}
}