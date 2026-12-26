package com.nexvary.smartcleaner;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs in-process, retaining a job across configuration changes without retaining its old window. */
final class ScanJob {
    static final int FULL=0, QUICK=1, SMART=2;
    static final ExecutorService WORKER=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static ScanJob active;
    final ScanControl control=new ScanControl();
    final ScanResult result=new ScanResult();
    final int mode,threshold;
    final String note;
    private final Context context;
    private final String volume;
    private final List<Uri> sources;
    private final boolean files;
    private boolean failed;
    private int rules;

    ScanJob(Context context,String note,String volume,List<Uri> sources,boolean files,int mode,int threshold) {
        this.context=context.getApplicationContext();
        this.note=note;
        this.volume=volume;
        this.sources=new ArrayList<>(sources);
        this.files=files;
        this.mode=mode;
        this.threshold=threshold;
        result.coverage.control=control;
        result.readOnly=files || sources.size()>1;
    }

    static ScanJob current() { return active; }
    boolean start() {
        if (active!=null || ScanStore.latest.cleanupActive) return false;
        active=this;
        if (sources.isEmpty()) ScanRecovery.begin(context);
        WORKER.execute(this::run);
        return true;
    }

    private void run() {
        control.attach();
        try (ScanWatch watch=new ScanWatch(context.getContentResolver(),sources.isEmpty())) {
            MediaScanner scanner=new MediaScanner(context);
            if (sources.isEmpty()) {
                Set<String> before=MediaStore.getExternalVolumeNames(context);
                scanner.discover(result,volume);
                Set<String> after=MediaStore.getExternalVolumeNames(context);
                if (!before.equals(after) || (!volume.isEmpty() && !"removable".equals(volume)
                        && !after.contains(volume))) result.coverage.skipped++;
            } else {
                StorageTreeScanner folders=new StorageTreeScanner(context);
                for (Uri uri:sources) {
                    if (result.coverage.interrupted()) break;
                    if (files) appendFile(uri);
                    else folders.append(uri,result);
                }
            }
            scanner.analyze(result,threshold,mode==QUICK,mode==SMART && sources.isEmpty());
            rules=ScanRules.enabled(context);
            if(rules!=0&&!control.cancelled())result.suggestions=ScanRules.count(result,rules);
            watch.protect(result);
        } catch (RuntimeException unavailable) {
            failed=true;
        } finally {
            control.detach();
            MAIN.post(this::finish);
        }
    }

    private void appendFile(Uri uri) {
        if (!"content".equals(uri.getScheme())) { result.coverage.skipped++; return; }
        String[] columns={OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        try (Cursor c=context.getContentResolver().query(uri,columns,null,null,null)) {
            if (c==null || !c.moveToFirst()) { result.coverage.failed++; return; }
            MediaItem item=new MediaItem(uri,c.getString(0),c.isNull(1)?-1:c.getLong(1),0,
                    context.getContentResolver().getType(uri),"");
            if (result.index(item)) MediaScanner.classify(item,result);
        } catch (RuntimeException error) { result.coverage.error(error); }
    }

    private void finish() {
        if (active!=this) return;
        active=null;
        if (sources.isEmpty()) ScanRecovery.clear(context);
        result.coverage.control=null;
        if (failed || control.cancelled() || result.coverage.cancelled || ScanStore.latest.cleanupActive) {
            failed=!control.cancelled();
            return;
        }
        ScanStore.latest=result;
        ScanStore.completed=!result.coverage.partial() && !result.mediaChanged;
        ScanStore.completedAt=System.currentTimeMillis();
        ScanStore.accessNote=note;
        ScanRules.remember(context,rules,result.suggestions,!ScanStore.completed);
    }

    boolean failed() { return failed; }
}
