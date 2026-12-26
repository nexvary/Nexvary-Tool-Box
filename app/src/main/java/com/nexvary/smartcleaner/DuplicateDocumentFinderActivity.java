package com.nexvary.smartcleaner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DuplicateDocumentFinderActivity extends BaseActivity {
    private static final int TREE = 8401;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextView out;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_duplicate_docs);
        out = findViewById(R.id.duplicateResults);
        findViewById(R.id.pickFolderDuplicates)
                .setOnClickListener(v -> StorageVolumePicker.choose(this, TREE, this::startTree));
    }

    private int revision;
    private java.util.concurrent.Future<?> job;
    private void publish(int token,String message){
        runOnUiThread(()->{
            if(token==revision&&!isFinishing()&&!isDestroyed())out.setText(message);
        });
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != TREE || result != RESULT_OK || data == null || data.getData() == null) return;

        Uri tree = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(
                    tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}

        startTree(tree);
    }

    private void startTree(Uri tree) {
        out.setText(R.string.scanning_storage);
        int token=++revision;
        if(job!=null)job.cancel(true);
        job=executor.submit(() -> scanStorage(tree,token));
    }

    private void scanStorage(Uri tree,int token) {
        ScanResult scan = new StorageTreeScanner(this).scan(tree,false);
        if (scan.coverage.cancelled) return;
        if (scan.coverage.partial() && scan.all.isEmpty()) {
            publish(token,getString(R.string.open_failed));
            return;
        }
        StringBuilder report = new StringBuilder();
        if (scan.coverage.partial()) report.append(scan.warning).append('\n');
        if (scan.duplicateGroups.isEmpty()) {
            if (!scan.coverage.partial()) report.append(getString(R.string.no_duplicates));
        } else {
            report.append(getString(R.string.duplicate_scan_summary,
                    scan.duplicateGroups.size(),FormatUtils.bytes(scan.reclaimableBytes())));
            for (List<MediaItem> members : scan.duplicateGroups.values()) {
                report.append("\n\n").append(getString(R.string.duplicate_group));
                for (MediaItem item : members) {
                    boolean kept = item == members.get(0) || ExclusionStore.isExcluded(this,item);
                    report.append("\n• ").append(kept ? getString(R.string.protected157,item.name) : item.name);
                }
            }
        }
        publish(token,report.toString());
    }

    @Override protected void onDestroy() {
        ++revision;
        executor.shutdownNow();
        super.onDestroy();
    }
}
