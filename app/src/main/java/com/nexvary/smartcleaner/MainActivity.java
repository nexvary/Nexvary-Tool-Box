package com.nexvary.smartcleaner;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends BaseActivity {
    private static final int REQ_MEDIA = 1001;
    private static final int REQ_TREE = 1002;

    private ProgressBar storageProgress;
    private TextView usedText, freeText, statusText;
    private Button scanButton, folderScanButton;
    private LinearLayout categoryContainer;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final StorageVolumePanel volumes = new StorageVolumePanel();
    private Button optionsButton, pauseButton, cancelButton;
    private ScanOptions options;
    private ScanJob watching;
    private boolean fullRequest;
    private boolean recoveryPrompt;
    private final Runnable tick=this::progress;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fullRequest=savedInstanceState!=null && savedInstanceState.getBoolean("fullRequest");
        setContentView(R.layout.activity_main);


        storageProgress = findViewById(R.id.storageProgress);
        usedText = findViewById(R.id.usedText);
        freeText = findViewById(R.id.freeText);
        statusText = findViewById(R.id.statusText);
        scanButton = findViewById(R.id.scanButton);
        folderScanButton = findViewById(R.id.folderScanButton);
        categoryContainer = findViewById(R.id.categoryContainer);


        options=new ScanOptions(this);
        optionsButton=findViewById(R.id.options161);
        pauseButton=findViewById(R.id.pause161);
        cancelButton=findViewById(R.id.cancel161);
        optionsButton.setOnClickListener(v->options.show());
        pauseButton.setOnClickListener(v->{
            if (watching!=null) watching.control.pause(!watching.control.paused());
            progress();
        });
        cancelButton.setOnClickListener(v->{
            if (watching!=null) watching.control.cancel();
            progress();
        });
        optionsChanged();
        updateStorage();
        if (ScanJob.current()==null) renderScanState();

        scanButton.setOnClickListener(v -> ensurePermissionAndScan());
        folderScanButton.setOnClickListener(v -> StorageVolumePicker.choose(this, REQ_TREE, this::startTreeScan));
    }


    private void updateStorage() {
        StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
        long total = stat.getTotalBytes();
        long free = stat.getAvailableBytes();
        long used = Math.max(0, total - free);
        int percent = total == 0 ? 0 : (int) ((used * 100L) / total);
        storageProgress.setProgress(percent);
        usedText.setText(getString(R.string.pair157,getString(R.string.phone_storage),
                getString(R.string.used_format,getString(R.string.used),FormatUtils.bytes(used),percent)));
        freeText.setText(getString(R.string.pair157,getString(R.string.free),FormatUtils.bytes(free)));
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasAnyMediaPermission() {
        if (Build.VERSION.SDK_INT >= 34) {
            return granted(Manifest.permission.READ_MEDIA_IMAGES)
                    || granted(Manifest.permission.READ_MEDIA_VIDEO)
                    || granted(Manifest.permission.READ_MEDIA_AUDIO)
                    || granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        }
        if (Build.VERSION.SDK_INT >= 33) {
            return granted(Manifest.permission.READ_MEDIA_IMAGES)
                    || granted(Manifest.permission.READ_MEDIA_VIDEO)
                    || granted(Manifest.permission.READ_MEDIA_AUDIO);
        }
        return granted(Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    private boolean hasFullMediaPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            return granted(Manifest.permission.READ_MEDIA_IMAGES)
                    && granted(Manifest.permission.READ_MEDIA_VIDEO)
                    && granted(Manifest.permission.READ_MEDIA_AUDIO);
        }
        return granted(Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    private void ensurePermissionAndScan() {
        if (hasAnyMediaPermission()) {
            startMediaScan();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.permission_title)
                .setMessage(R.string.permission_desc)
                .setOnCancelListener(d->fullRequest=false)
                .setNegativeButton(R.string.cancel, (d,i)->fullRequest=false)
                .setPositiveButton(R.string.grant, (d, w) -> requestMediaPermissions())
                .show();
    }

    private void requestMediaPermissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
            }, REQ_MEDIA);
        } else {
            List<String> permissions = new ArrayList<>();
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            requestPermissions(permissions.toArray(new String[0]), REQ_MEDIA);
        }
    }

    @Override public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MEDIA) {
            if (hasAnyMediaPermission()) {
                startMediaScan();
            } else {
                fullRequest=false;
                statusText.setText(R.string.media_permission_denied);
                renderNotScannedCard();
            }
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode==ScanOptions.FILES && resultCode==RESULT_OK && data!=null) {
            List<Uri> files=new ArrayList<>();
            android.content.ClipData clip=data.getClipData();
            if (clip!=null) {
                for (int i=0;i<clip.getItemCount();i++) {
                    Uri u=clip.getItemAt(i).getUri();
                    if (u!=null) files.add(u);
                }
            } else if (data.getData()!=null) files.add(data.getData());
            if (!files.isEmpty()) startSources(files,true);
        }
        if (requestCode == REQ_TREE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri tree = data.getData();
            int flags = data.getFlags() & (
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                persist(tree, flags);
            } catch (Exception ignored) {}
            startTreeScan(tree);
        }
    }

    void optionsChanged() { optionsButton.setText(options.summary()); }

    private void startMediaScan() {
        String access=getString(hasFullMediaPermission()?R.string.full_media_access:R.string.partial_media_access);
        if (fullRequest) {
            launchScan(access+" · "+getString(R.string.all_volumes161),"",java.util.Collections.emptyList(),false);
            fullRequest=false;
            return;
        }
        launchScan(access+" · "+options.label(),options.volume(),java.util.Collections.emptyList(),false);
    }

    private void startTreeScan(Uri tree) {
        startSources(java.util.Collections.singletonList(tree),false);
    }

    void startSources(List<Uri> sources,boolean files) {
        String access=getString(files || sources.size()>1?R.string.readonly161:R.string.folder_scan_access);
        launchScan(access,"",sources,files);
    }

    private void launchScan(String note,String volume,List<Uri> sources,boolean files) {
        ScanJob job=new ScanJob(this,note,volume,sources,files,fullRequest?ScanJob.FULL:options.mode(),options.threshold());
        if (!job.start()) {
            android.widget.Toast.makeText(this,R.string.busy161,android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        watching=job;
        progress();
    }

    @Override protected void onStart() {
        super.onStart();
        if (ScanJob.current()!=null) watching=ScanJob.current();
        if (watching!=null) progress();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("fullRequest",fullRequest);
        super.onSaveInstanceState(out);
    }

    @Override protected void onAuthorized() {
        if (getIntent().getBooleanExtra(Dashboard.FULL_SCAN,false)) {
            getIntent().removeExtra(Dashboard.FULL_SCAN);
            if (ScanJob.current()==null) {
                fullRequest=true;
                ensurePermissionAndScan();
            }
        } else if (!recoveryPrompt && !fullRequest && ScanJob.current()==null && ScanRecovery.pending(this)) {
            recoveryPrompt=true;
            new AlertDialog.Builder(this).setTitle(R.string.interrupted161)
                    .setMessage(R.string.retry_notice161)
                    .setNegativeButton(android.R.string.cancel,(d,i)->ScanRecovery.clear(this))
                    .setPositiveButton(R.string.retry161,(d,i)->{
                        ScanRecovery.clear(this);
                        if (ScanJob.current()==null) ensurePermissionAndScan();
                    }).show();
        }
    }

    @Override protected void onStop() {
        statusText.removeCallbacks(tick);
        super.onStop();
    }

    private void progress() {
        statusText.removeCallbacks(tick);
        ScanJob job=watching;
        if (job==null) return;
        boolean active=job==ScanJob.current();
        scanButton.setEnabled(!active);
        folderScanButton.setEnabled(!active);
        optionsButton.setEnabled(!active);
        pauseButton.setVisibility(active?android.view.View.VISIBLE:android.view.View.GONE);
        cancelButton.setVisibility(active?android.view.View.VISIBLE:android.view.View.GONE);
        if (!active) {
            watching=null;
            renderScanState();
            if (job.failed() || job.control.cancelled()) {
                statusText.setText(getString(job.failed()?R.string.failed161:R.string.cancelled161));
            }
            return;
        }
        categoryContainer.removeAllViews();
        ScanCoverage c=job.result.coverage;
        pauseButton.setEnabled(!job.control.cancelled());
        pauseButton.setText(job.control.paused()?R.string.resume161:R.string.pause161);
        String phase=getString(c.phase==0?R.string.scanning_storage:c.phase==1?R.string.hashing161:R.string.visual161);
        if (job.control.paused()) phase=getString(R.string.paused161);
        if (job.control.cancelled()) phase=getString(R.string.cancelling161);
        String message=getString(R.string.progress161,phase,c.found,c.processed,job.control.elapsedMillis()/1000);
        long eta=c.estimateSeconds(job.control.elapsedMillis());
        if (eta>0 && !job.control.paused() && !job.control.cancelled())
            message+="\n"+getString(R.string.eta161,eta);
        if (!message.contentEquals(statusText.getText())) statusText.setText(message);
        statusText.postDelayed(tick,400);
    }

    @Override protected void onRestart() {
        super.onRestart();
        if (watching==null && ScanJob.current()==null) {
            ScanStore.latest.refreshProtection(this);
            renderScanState();
        }
    }

    private void finishScan(ScanResult result, String accessNote) {
        scanButton.setEnabled(true);
        folderScanButton.setEnabled(true);
        ScanCoverage c = result.coverage;
        String heading;
        if (c.partial()) {
            heading = c.cancelled ? getString(R.string.scan_cancelled160)
                    : getString(R.string.scan_access_problem, accessNote, result.warning);
        } else if (result.all.isEmpty()) {
            heading = getString(R.string.scan_completed_empty, accessNote);
        } else {
            heading = getString(R.string.scan_complete_summary,
                    result.all.size(), FormatUtils.bytes(result.reviewBytes()), accessNote);
        }
        String coverage = getString(R.string.scan_coverage160, c.scanned, c.discovered,
                c.percent(), c.durationMillis, c.permissionDenied, c.failed, c.skipped, c.unknownSize);
        String totals = getString(R.string.scan_totals160,
                result.all.size(), FormatUtils.bytes(result.totalBytes()),
                FormatUtils.bytes(result.reclaimableBytes()), c.protectedCopies, c.excluded);
        if (result.verifiedDeletedBytes > 0) totals += "\n" + getString(
                R.string.deleted_bytes160,FormatUtils.bytes(result.verifiedDeletedBytes));
        if (c.partial()) heading += "\n" + getString(R.string.scan_review160, FormatUtils.bytes(result.reviewBytes()));
        if (result.indexFailed) totals+="\n"+getString(R.string.index_error161);
        if (result.digestCacheHits>0 || result.similarityCacheHits>0)
            totals+="\n"+getString(R.string.reused161,result.digestCacheHits,result.similarityCacheHits);
        if(result.suggestions!=null && ScanRules.enabled(this)!=0)
            totals+="\n"+ScanRules.report(this,result.suggestions);
        if (result.mediaChanged) heading+="\n"+getString(R.string.changed161);
        statusText.setText(getString(R.string.scan_report160, heading, coverage, totals));

        renderCategories(result);
        volumes.refresh(this, categoryContainer, executor);
        updateStorage();
    }

    private void renderScanState() {
        if (ScanStore.completed || ScanStore.completedAt != 0) {
            finishScan(ScanStore.latest, ScanStore.accessNote);
        } else {
            volumes.refresh(this, categoryContainer, executor);
            statusText.setText(R.string.scan_not_started);
            renderNotScannedCard();
        }
    }

    private void renderNotScannedCard() {
        categoryContainer.removeAllViews();
        TextView note = new TextView(this);
        note.setText(R.string.scan_not_started_desc);
        note.setTextColor(getColor(R.color.muted));
        note.setTextSize(15);
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(16), dp(22), dp(16), dp(22));
        note.setBackgroundResource(R.drawable.bg_panel);
        categoryContainer.addView(note);
    }

    private long totalSize(List<MediaItem> list) {
        return ScanResult.bytes(list);
    }

    private void renderCategories(ScanResult result) {
        categoryContainer.removeAllViews();
        addCategory("all",R.string.all161,R.string.all_desc161,result.all);
        addCategory("duplicates", R.string.duplicates, R.string.duplicates_desc, result.duplicates);
        addCategory("similar", R.string.similar_images, R.string.similar_images_desc, result.similarImages);
        addCategory("screenshots", R.string.screenshots, R.string.screenshots_desc, result.screenshots);
        addCategory("large", R.string.large_files, R.string.large_files_desc, result.largeFiles);
        addCategory("downloads", R.string.downloads, R.string.downloads_desc, result.downloads);
        addCategory("apk", R.string.apk_files, R.string.apk_files_desc, result.apkFiles);
        if (!result.protectedItems.isEmpty())
            addCategory("protected",R.string.exclusions160,R.string.protect_hint,result.protectedItems);
        addCategory("old", R.string.old_media, R.string.old_media_desc, result.oldMedia);
    }

    private void addCategory(String type, int titleRes, int descRes, List<MediaItem> items) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackgroundResource(R.drawable.bg_panel);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(9);
        card.setLayoutParams(params);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(getColor(R.color.silver));
        title.setTextSize(16);
        title.setTypeface(null,android.graphics.Typeface.BOLD);

        TextView count = new TextView(this);
        count.setText(getString(R.string.pair157,Integer.toString(items.size()),FormatUtils.bytes(totalSize(items))));
        count.setTextColor(items.isEmpty()
                ? getColor(R.color.muted)
                : getColor(R.color.electric_cyan));
        count.setTextSize(13);
        count.setGravity(Gravity.END);

        row.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(count, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView desc = new TextView(this);
        desc.setText(descRes);
        desc.setTextColor(getColor(R.color.muted));
        desc.setTextSize(13);
        desc.setPadding(0, dp(5), 0, 0);

        card.addView(row);
        card.addView(desc);

        card.setOnClickListener(v -> {
            if (items.isEmpty()) {
                android.widget.Toast.makeText(
                        this, ScanStore.completed ? R.string.no_matching_after_scan : R.string.scan_partial160,
                        android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, DetailsActivity.class);
            intent.putExtra("type", type);
            intent.putExtra("title", getString(titleRes));
            startActivity(intent);
        });

        categoryContainer.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        options.cancelSearch();
        if (isFinishing() && watching!=null && watching.control.paused()) watching.control.cancel();
        executor.shutdownNow();
        super.onDestroy();
    }
}
