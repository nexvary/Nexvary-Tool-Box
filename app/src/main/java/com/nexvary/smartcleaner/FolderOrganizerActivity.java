package com.nexvary.smartcleaner;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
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
                .setOnClickListener(v -> StorageVolumePicker.choose(this, TREE));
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
            Uri root = DocumentsContract.buildDocumentUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            walk(root, counts, 0);

            StringBuilder result = new StringBuilder();
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                result.append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
            }
            publish(token,result.toString().trim());
        } catch (Exception error) {
            publish(token,getString(R.string.open_failed));
        }
    }

    private void walk(Uri document, Map<String, Integer> counts, int depth) throws Exception {
        if (depth > 40 || Thread.currentThread().isInterrupted()) throw new java.io.IOException();

        String id = DocumentsContract.getDocumentId(document);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(document, id);

        try (Cursor cursor = getContentResolver().query(
                children,
                new String[]{
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                },
                null, null, null)) {
            if (cursor == null) throw new java.io.IOException();

            while (cursor.moveToNext() && !Thread.currentThread().isInterrupted()) {
                String childId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                Uri child = DocumentsContract.buildDocumentUriUsingTree(document, childId);

                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    walk(child, counts, depth + 1);
                    continue;
                }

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
        }
    }

    @Override protected void onDestroy() {
        ++revision;
        executor.shutdownNow();
        super.onDestroy();
    }
}
