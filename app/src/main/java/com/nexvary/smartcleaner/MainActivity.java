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
    private boolean autoScanStarted = false;
    private boolean permissionPromptShown = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        storageProgress = findViewById(R.id.storageProgress);
        usedText = findViewById(R.id.usedText);
        freeText = findViewById(R.id.freeText);
        statusText = findViewById(R.id.statusText);
        scanButton = findViewById(R.id.scanButton);
        folderScanButton = findViewById(R.id.folderScanButton);
        categoryContainer = findViewById(R.id.categoryContainer);


        updateStorage();
        renderScanState();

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
                .setNegativeButton(R.string.cancel, null)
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
                statusText.setText(R.string.media_permission_denied);
                renderNotScannedCard();
            }
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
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

    private void startMediaScan() {
        setScanning(true, getString(R.string.scanning_media));
        executor.execute(() -> {
            ScanResult result = new MediaScanner(this).scan();
            String note = hasFullMediaPermission()
                    ? getString(R.string.full_media_access)
                    : getString(R.string.partial_media_access);

            publish(result, note);
        });
    }

    private void startTreeScan(Uri tree) {
        setScanning(true, getString(R.string.scanning_storage));
        executor.execute(() -> {
            ScanResult result = new StorageTreeScanner(this).scan(tree);
            String note = getString(R.string.folder_scan_access);

            publish(result, note);
        });
    }

    private void publish(ScanResult result, String note) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            ScanStore.latest = result;
            ScanStore.completed = !result.coverage.partial();
            ScanStore.completedAt = System.currentTimeMillis();
            ScanStore.accessNote = note;
            finishScan(result, note);
        });
    }

    @Override protected void onRestart() {
        super.onRestart();
        if (scanButton.isEnabled()) {
            ScanStore.latest.refreshProtection(this);
            renderScanState();
        }
    }

    private void setScanning(boolean scanning, String message) {
        scanButton.setEnabled(!scanning);
        folderScanButton.setEnabled(!scanning);
        statusText.setText(message);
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
        statusText.setText(getString(R.string.scan_report160, heading, coverage, totals));

        renderCategories(result);
        updateStorage();
    }

    private void renderScanState() {
        if (ScanStore.completed || ScanStore.completedAt != 0) {
            finishScan(ScanStore.latest, ScanStore.accessNote);
        } else {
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
        executor.shutdownNow();
        super.onDestroy();
    }
}
