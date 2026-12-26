package com.nexvary.smartcleaner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FolderOrganizerActivity extends BaseActivity {
    private static final int TREE = 8501;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextView out;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_folder_organizer);
        out = findViewById(R.id.organizerResults);
        findViewById(R.id.pickFolderOrganizer)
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
        job=executor.submit(() -> analyze(tree,token));
    }

    private void analyze(Uri tree,int token) {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        counts.put("Documents", 0);
        counts.put("Images", 0);
        counts.put("Video", 0);
        counts.put("Audio", 0);
        counts.put("Archives", 0);
        counts.put("Apps", 0);
        counts.put("Other", 0);

        try {
            ScanResult scan = new StorageTreeScanner(this).list(tree);
            if (scan.coverage.cancelled) return;
            if (scan.coverage.partial() && scan.all.isEmpty()) throw new java.io.IOException();
            for (MediaItem item : scan.all) {
                String name = item.name;
                String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
                String key = "Other";
                if (n.matches(".*\\.(pdf|docx?|xlsx?|pptx?|txt|csv|epub)$")) key = "Documents";
                else if (n.matches(".*\\.(jpg|jpeg|png|webp|gif|bmp|heic|heif)$")) key = "Images";
                else if (n.matches(".*\\.(mp4|mkv|webm|3gp|avi|mov|m4v)$")) key = "Video";
                else if (n.matches(".*\\.(mp3|wav|ogg|m4a|aac|flac)$")) key = "Audio";
                else if (n.matches(".*\\.(zip|rar|7z|tar|gz)$")) key = "Archives";
                else if (n.endsWith(".apk")) key = "Apps";
                counts.put(key, counts.get(key) + 1);
            }
            StringBuilder result = new StringBuilder();
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                result.append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
            }
            if (scan.coverage.partial()) result.append(getString(R.string.scan_partial160));
            publish(token,result.toString().trim());
        } catch (Exception error) {
            publish(token,getString(R.string.open_failed));
        }
    }

    @Override protected void onDestroy() {
        ++revision;
        executor.shutdownNow();
        super.onDestroy();
    }
}
