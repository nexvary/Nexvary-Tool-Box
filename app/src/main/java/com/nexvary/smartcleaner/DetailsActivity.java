package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.RecoverableSecurityException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.DocumentsContract;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class DetailsActivity extends BaseActivity {
    private static final int REQ_DELETE = 2201;
    private final ArrayList<MediaItem> items = new ArrayList<>();
    private FileAdapter adapter;
    private TextView infoText;
    private String type;
    private State state;

    // Retain only in memory. Never replay a destructive request after process death.
    private static final class State {
        final CleanupSelection selection = new CleanupSelection(ScanStore.latest);
        final ArrayList<MediaItem> pending = new ArrayList<>();
        final ArrayList<MediaItem> deleted = new ArrayList<>();
        int requested;
        boolean busy;
        DetailsActivity screen;
    }

    @Override public Object onRetainNonConfigurationInstance() { return state; }
    @Override protected void onDestroy() {
        if (state.screen == this) state.screen = null;
        // A lost system confirmation must never be resubmitted. Force a rescan
        // if the user closes the requesting screen during a system operation.
        if (isFinishing() && state.busy && state.selection.scan == ScanStore.latest) {
            ScanStore.completed = false;
            ScanStore.completedAt = 0;
            ScanStore.latest = new ScanResult();
        }
        super.onDestroy();
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_details);
        type = getIntent().getStringExtra("type");
        String title = getIntent().getStringExtra("title");
        state = (State)getLastNonConfigurationInstance();
        if (state == null) state = new State();
        state.screen = this;
        ((TextView)findViewById(R.id.titleText)).setText(title == null ? getString(R.string.app_name) : title);
        infoText = findViewById(R.id.infoText);
        ListView list = findViewById(R.id.listView);
        adapter = new FileAdapter(this,items);
        list.setAdapter(adapter);
        findViewById(R.id.selectAllButton).setOnClickListener(v -> {
            boolean add = state.selection.checked.isEmpty();
            for (MediaItem item : items) state.selection.select(item,add && canSelect(item));
            refresh();
        });
        findViewById(R.id.deleteButton).setOnClickListener(v -> confirmDelete());
        refresh();
    }

    boolean canSelect(MediaItem item) {
        return !state.busy && state.selection.scan == ScanStore.latest
                && state.selection.available(item) && !ExclusionStore.isExcluded(this,item);
    }
    int groupNumber(MediaItem item) { return state.selection.number(item); }
    boolean isSelected(MediaItem item) { return state.selection.checked.contains(item); }
    void select(MediaItem item, boolean value) {
        if (canSelect(item)) state.selection.select(item,value);
        updateInfo();
    }
    void options(MediaItem item) {
        if (state.selection.scan.cleanupActive) return;
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle(item.name)
                .setNegativeButton(R.string.cancel,null)
                .setPositiveButton(ExclusionStore.isExcluded(this,item) ? R.string.unprotect160 : R.string.protect160,
                    (d,w) -> {
                        ExclusionStore.toggle(this,item);
                        Toast.makeText(this,ExclusionStore.isExcluded(this,item) ? R.string.excluded_on : R.string.excluded_off,Toast.LENGTH_SHORT).show();
                        state.selection.scan.refreshProtection(this);
                        state.selection.select(item,false);
                        refresh();
                    });
        if (state.selection.keeper(item) != null)
            dialog.setNeutralButton(R.string.keep160,(d,w) -> { state.selection.keep(item); refresh(); });
        dialog.show();
    }
    private void refresh() {
        items.clear();
        items.addAll(state.selection.scan.byType(type));
        findViewById(R.id.deleteButton).setEnabled(!state.busy);
        findViewById(R.id.selectAllButton).setEnabled(!state.busy && !"similar".equals(type));
        adapter.notifyDataSetChanged();
        updateInfo();
    }
    private void updateInfo() {
        Set<MediaItem> checked = state.selection.checked;
        ((TextView)findViewById(R.id.selectAllButton)).setText(checked.isEmpty() ? R.string.select_all : R.string.clear160);
        if (state.busy) infoText.setText(R.string.working);
        else if (items.isEmpty()) infoText.setText(R.string.no_items);
        else infoText.setText(getString(R.string.count160,checked.size(),items.size()));
    }

    private void confirmDelete() {
        ArrayList<MediaItem> selected = new ArrayList<>();
        Set<String> kept = new LinkedHashSet<>();
        StringBuilder locations = new StringBuilder(getString(R.string.safe_delete));
        for (MediaItem item : items) {
            if (!isSelected(item) || !canSelect(item)) continue;
            selected.add(item);
            locations.append("\n").append(item.uri);
            MediaItem keeper = state.selection.keeper(item);
            if (keeper != null) kept.add(keeper.uri.toString());
        }
        if (selected.isEmpty()) { Toast.makeText(this,R.string.no_items,Toast.LENGTH_SHORT).show(); return; }
        for (String uri : kept) locations.append("\n").append(getString(R.string.protected157,uri));
        new AlertDialog.Builder(this).setTitle(R.string.delete_selected)
                .setMessage(getString(R.string.delete_prompt,selected.size(),FormatUtils.bytes(ScanResult.bytes(selected)),locations))
                .setNegativeButton(R.string.cancel,null)
                .setPositiveButton(R.string.delete_selected,(d,w) -> {
                    if (state.selection.scan.cleanupActive || state.selection.scan != ScanStore.latest) return;
                    state.selection.scan.cleanupActive = true;
                    state.requested = selected.size();
                    state.busy = true;
                    refresh();
                    execute(selected,false);
                }).show();
    }

    private void execute(List<MediaItem> selected,boolean authorized) {
        State job = state;
        new Thread(() -> {
            CleanupVerifier verifier = new CleanupVerifier(getApplicationContext(),job.selection);
            ArrayList<Uri> uris = new ArrayList<>();
            PendingIntent prompt = null;
            for (MediaItem item : selected) {
                try {
                    if (authorized && Build.VERSION.SDK_INT >= 30) {
                        if (verifier.absent(item)) job.deleted.add(item);
                        continue;
                    }
                    if (!SessionGuard.unlocked || !verifier.eligible(item) || !SessionGuard.unlocked
                            || job.selection.scan != ScanStore.latest) continue;
                    if (DocumentsContract.isDocumentUri(this,item.uri)) {
                        if (DocumentsContract.deleteDocument(getContentResolver(),item.uri)
                                && verifier.absent(item)) job.deleted.add(item);
                    } else if (Build.VERSION.SDK_INT >= 30) {
                        uris.add(item.uri);
                        job.pending.add(item);
                    } else if (getContentResolver().delete(item.uri,null,null)>0 && verifier.absent(item)) {
                        job.deleted.add(item);
                    }
                } catch (RecoverableSecurityException e) {
                    if (!authorized && prompt == null && Build.VERSION.SDK_INT == 29) {
                        prompt = e.getUserAction().getActionIntent();
                        job.pending.add(item);
                    }
                } catch (Exception unavailable) { /* Keep unverified rows for review. */ }
            }
            if (Build.VERSION.SDK_INT >= 30 && !uris.isEmpty()) {
                try { prompt = MediaStore.createDeleteRequest(getContentResolver(),uris); }
                catch (RuntimeException denied) { job.pending.clear(); }
            }
            PendingIntent request = prompt;
            runOnUiThread(() -> {
                DetailsActivity screen = job.screen;
                if (screen != null && request != null && SessionGuard.unlocked) {
                    try {
                        screen.startIntentSenderForResult(request.getIntentSender(),REQ_DELETE,null,0,0,0);
                        return;
                    } catch (Exception denied) { /* Report partial outcome below. */ }
                }
                finishJob(job);
            });
        },"cleanup-verification").start();
    }

    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code != REQ_DELETE || state.pending.isEmpty()) return;
        ArrayList<MediaItem> requested = new ArrayList<>(state.pending);
        state.pending.clear();
        if (result == RESULT_OK) execute(requested,true);
        else finishJob(state);
    }

    private static void finishJob(State job) {
        job.pending.clear();
        job.busy = false;
        job.selection.scan.cleanupActive = false;
        if (job.selection.scan == ScanStore.latest) ScanStore.removeItems(job.deleted);
        job.selection.checked.removeAll(job.deleted);
        DetailsActivity screen = job.screen;
        if (screen != null) {
            screen.refresh();
            Toast.makeText(screen,screen.getString(R.string.result160,job.deleted.size(),job.requested-job.deleted.size()),
                    Toast.LENGTH_LONG).show();
        }
        job.deleted.clear();
    }
}
