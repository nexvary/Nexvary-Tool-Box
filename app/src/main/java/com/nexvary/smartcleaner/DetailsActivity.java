package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.RecoverableSecurityException;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentSender;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.DocumentsContract;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class DetailsActivity extends BaseActivity {
    private static final int REQ_DELETE = 2201;
    private final ArrayList<MediaItem> items = new ArrayList<>();
    private FileAdapter adapter;
    private TextView infoText;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);
        String type = getIntent().getStringExtra("type");
        String title = getIntent().getStringExtra("title");
        if (type == null) type = "all";
        items.addAll(ScanStore.latest.byType(type));

        ((TextView) findViewById(R.id.titleText)).setText(title == null ? getString(R.string.app_name) : title);
        infoText = findViewById(R.id.infoText);
        ListView list = findViewById(R.id.listView);
        adapter = new FileAdapter(this, items); list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, view, position, id) -> { MediaItem item = items.get(position); ExclusionStore.toggle(this, item); item.selected = false; adapter.notifyDataSetChanged(); Toast.makeText(this, ExclusionStore.isExcluded(this,item) ? R.string.excluded_on : R.string.excluded_off, Toast.LENGTH_SHORT).show(); return true; });
        updateInfo();

        ((Button)findViewById(R.id.selectAllButton)).setOnClickListener(v -> { for (MediaItem i : items) i.selected = !ExclusionStore.isExcluded(this, i); adapter.notifyDataSetChanged(); updateInfo(); });
        ((Button)findViewById(R.id.deleteButton)).setOnClickListener(v -> confirmDelete());
    }


    private void updateInfo() {
        if (items.isEmpty()) infoText.setText(R.string.no_items);
        else {
            long total = 0; for (MediaItem i : items) total += i.size;
            infoText.setText(items.size() + " files • " + FormatUtils.bytes(total) + "\n" + getString(R.string.safe_delete));
        }
    }

    private void confirmDelete() {
        ArrayList<MediaItem> selected = new ArrayList<>();
        for (MediaItem i : items) if (i.selected && !ExclusionStore.isExcluded(this, i)) selected.add(i);
        if (selected.isEmpty()) { Toast.makeText(this, R.string.no_items, Toast.LENGTH_SHORT).show(); return; }
        long bytes = 0; for (MediaItem i : selected) bytes += i.size;
        final long totalBytes = bytes;
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_selected)
                .setMessage(selected.size() + " files • " + FormatUtils.bytes(totalBytes) + "\n\n" + getString(R.string.safe_delete))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_selected, (d, w) -> requestSystemDelete(selected))
                .show();
    }

    private void requestSystemDelete(ArrayList<MediaItem> selected) {
        ArrayList<Uri> mediaUris = new ArrayList<>();
        boolean deletedDocument = false;

        for (MediaItem item : selected) {
            Uri uri = item.uri;
            boolean documentUri = Build.VERSION.SDK_INT >= 19
                    && DocumentsContract.isDocumentUri(this, uri);
            if (documentUri) {
                try {
                    if (DocumentsContract.deleteDocument(getContentResolver(), uri)) {
                        deletedDocument = true;
                    }
                } catch (Exception error) {
                    Toast.makeText(this,
                            getString(R.string.could_not_delete_file) + ": " + item.name,
                            Toast.LENGTH_SHORT).show();
                }
            } else {
                mediaUris.add(uri);
            }
        }

        if (!mediaUris.isEmpty() && Build.VERSION.SDK_INT >= 30) {
            try {
                PendingIntent pi = MediaStore.createDeleteRequest(getContentResolver(), mediaUris);
                startIntentSenderForResult(pi.getIntentSender(), REQ_DELETE, null, 0, 0, 0);
            } catch (Exception error) {
                Toast.makeText(this, String.valueOf(error.getMessage()), Toast.LENGTH_LONG).show();
            }
            if (deletedDocument) refreshDeletedDocumentsOnly(selected);
            return;
        }

        if (!mediaUris.isEmpty()) {
            for (Uri uri : mediaUris) {
                try {
                    getContentResolver().delete(uri, null, null);
                } catch (RecoverableSecurityException rse) {
                    if (Build.VERSION.SDK_INT >= 29) {
                        try {
                            startIntentSenderForResult(
                                    rse.getUserAction().getActionIntent().getIntentSender(),
                                    REQ_DELETE, null, 0, 0, 0);
                        } catch (IntentSender.SendIntentException ignored) {}
                    }
                } catch (Exception ignored) {}
            }
        }

        refreshAfterDelete();
    }

    private void refreshDeletedDocumentsOnly(ArrayList<MediaItem> selected) {
        ArrayList<MediaItem> deleted = new ArrayList<>();
        for (MediaItem item : selected) {
            if (item.selected
                    && Build.VERSION.SDK_INT >= 19
                    && DocumentsContract.isDocumentUri(this, item.uri)) {
                deleted.add(item);
            }
        }
        ScanStore.removeItems(deleted);
        items.removeAll(deleted);
        adapter.notifyDataSetChanged();
        updateInfo();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_DELETE && resultCode == RESULT_OK) refreshAfterDelete();
    }

    private void refreshAfterDelete() {
        ArrayList<MediaItem> deleted = new ArrayList<>();
        for (MediaItem item : items) if (item.selected) deleted.add(item);
        ScanStore.removeItems(deleted);
        items.removeAll(deleted);
        adapter.notifyDataSetChanged();
        updateInfo();
        Toast.makeText(this, R.string.delete_done, Toast.LENGTH_SHORT).show();
    }
}
