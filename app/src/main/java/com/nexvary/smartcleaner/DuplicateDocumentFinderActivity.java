package com.nexvary.smartcleaner;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.TextView;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DuplicateDocumentFinderActivity extends BaseActivity {
    private static final int TREE = 8401;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextView out;

    private static final class Entry {
        final Uri uri;
        final String name;
        final long size;
        Entry(Uri uri, String name, long size) {
            this.uri = uri;
            this.name = name;
            this.size = size;
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_duplicate_docs);
        out = findViewById(R.id.duplicateResults);
        findViewById(R.id.pickFolderDuplicates)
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
        job=executor.submit(() -> scanStorage(tree,token));
    }

    private void scanStorage(Uri tree,int token) {
        try {
            LinkedHashMap<Long, List<Entry>> bySize = new LinkedHashMap<>();
            Uri root = DocumentsContract.buildDocumentUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            collect(root, bySize, 0);

            LinkedHashMap<String, List<Entry>> duplicates = new LinkedHashMap<>();
            boolean unknown=bySize.containsKey(-1L);
            java.util.HashSet<Uri> visited=new java.util.HashSet<>();

            for (Map.Entry<Long, List<Entry>> group : bySize.entrySet()) {
                List<Entry> sameSize = group.getValue();
                if (!unknown && sameSize.size() < 2) continue;

                for (Entry entry : sameSize) {
                    if(!visited.add(entry.uri))continue;
                    long[] count={0};
                    String hash=hash(entry.uri,count);
                    if(entry.size>=0&&entry.size!=count[0])throw new java.io.IOException();
                    String key=count[0]+":"+hash;
                    duplicates.computeIfAbsent(key,k->new ArrayList<>()).add(new Entry(entry.uri,entry.name,count[0]));
                }
            }

            StringBuilder result = new StringBuilder();
            int duplicateGroups = 0;
            long reclaimable = 0;

            for (Map.Entry<String, List<Entry>> group : duplicates.entrySet()) {
                List<Entry> same = group.getValue();
                if (same.size() < 2) continue;
                duplicateGroups++;
                long fileSize = same.get(0).size;
                reclaimable += fileSize * (same.size() - 1L);
                result.append(getString(R.string.duplicate_group))
                        .append(" • ")
                        .append(FormatUtils.bytes(fileSize))
                        .append('\n');
                for (Entry entry : same) {
                    result.append("• ").append(entry.name).append('\n');
                }
                result.append('\n');
            }

            final String text;
            if (duplicateGroups == 0) {
                text = getString(R.string.no_duplicates);
            } else {
                text = getString(R.string.duplicate_scan_summary,
                        duplicateGroups, FormatUtils.bytes(reclaimable))
                        + "\n\n" + result;
            }
            publish(token,text);
        } catch (Exception error) {
            publish(token,getString(R.string.open_failed));
        }
    }

    private void collect(Uri document, Map<Long, List<Entry>> bySize, int depth) throws Exception {
        if (depth > 40 || Thread.currentThread().isInterrupted()) throw new java.io.IOException();

        String documentId = DocumentsContract.getDocumentId(document);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(document, documentId);

        try (Cursor cursor = getContentResolver().query(
                children,
                new String[]{
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_SIZE
                },
                null, null, null)) {

            if (cursor == null) throw new java.io.IOException();

            while (cursor.moveToNext() && !Thread.currentThread().isInterrupted()) {
                String childId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                long size = cursor.isNull(3) ? -1L : cursor.getLong(3);

                Uri child = DocumentsContract.buildDocumentUriUsingTree(document, childId);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    collect(child, bySize, depth + 1);
                } else {
                    if(size<0)size=-1L;
                    bySize.computeIfAbsent(size, k -> new ArrayList<>())
                            .add(new Entry(child, name == null ? "(unnamed)" : name, size));
                }
            }
        }
    }

    private String hash(Uri uri,long[] count) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] buffer = new byte[64 * 1024];
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) throw new java.io.IOException("Unable to open file");
            int n;
            while ((n = input.read(buffer)) > 0) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                count[0]+=n;
                digest.update(buffer, 0, n);
            }
        }

        StringBuilder out = new StringBuilder();
        for (byte b : digest.digest()) out.append(String.format(Locale.US, "%02x", b));
        return out.toString();
    }

    @Override protected void onDestroy() {
        ++revision;
        executor.shutdownNow();
        super.onDestroy();
    }
}
