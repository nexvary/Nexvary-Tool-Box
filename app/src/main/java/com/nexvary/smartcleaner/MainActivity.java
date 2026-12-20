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

        findViewById(R.id.allInOneButton).setOnClickListener(
                v -> startActivity(new Intent(this, AllInOneHubActivity.class)));

        storageProgress = findViewById(R.id.storageProgress);
        usedText = findViewById(R.id.usedText);
        freeText = findViewById(R.id.freeText);
        statusText = findViewById(R.id.statusText);
        scanButton = findViewById(R.id.scanButton);
        folderScanButton = findViewById(R.id.folderScanButton);
        categoryContainer = findViewById(R.id.categoryContainer);

        Button virusButton = findViewById(R.id.virusButton);
        Button appsButton = findViewById(R.id.appsButton);
        Button securityCenterButton = findViewById(R.id.securityCenterButton);
        Button scamShieldButton = findViewById(R.id.scamShieldButton);
        Button safetyHubButton = findViewById(R.id.safetyHubButton);
        Button utilitySuiteButton = findViewById(R.id.utilitySuiteButton);

        updateStorage();
        renderScanState();

        scanButton.setOnClickListener(v -> ensurePermissionAndScan());
        folderScanButton.setOnClickListener(v -> StorageVolumePicker.choose(this, REQ_TREE));
        virusButton.setOnClickListener(v -> startActivity(new Intent(this, VirusScanActivity.class)));
        appsButton.setOnClickListener(v -> startActivity(new Intent(this, AppsAnalyzerActivity.class)));
        securityCenterButton.setOnClickListener(v -> startActivity(new Intent(this, SecurityCenterActivity.class)));
        scamShieldButton.setOnClickListener(v -> startActivity(new Intent(this, ScamShieldActivity.class)));
        safetyHubButton.setOnClickListener(v -> startActivity(new Intent(this, SafetyHubActivity.class)));
        utilitySuiteButton.setOnClickListener(v -> startActivity(new Intent(this, UtilitySuiteActivity.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!autoScanStarted && !ScanStore.completed && hasAnyMediaPermission()) {
            autoScanStarted = true;
            startMediaScan();
        } else if (!ScanStore.completed && !hasAnyMediaPermission() && !permissionPromptShown) {
            permissionPromptShown = true;
            ensurePermissionAndScan();
        }
    }

    private void updateStorage() {
        StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
        long total = stat.getTotalBytes();
        long free = stat.getAvailableBytes();
        long used = Math.max(0, total - free);
        int percent = total == 0 ? 0 : (int) ((used * 100L) / total);
        storageProgress.setProgress(percent);
        usedText.setText(getString(R.string.used) + ": " + FormatUtils.bytes(used) + " (" + percent + "%)");
        freeText.setText(getString(R.string.free) + ": " + FormatUtils.bytes(free));
    }

    private boolean granted(String permission) {
        return Build.VERSION.SDK_INT < 23
                || checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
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
            if (Build.VERSION.SDK_INT <= 28) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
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
                getContentResolver().takePersistableUriPermission(tree, flags);
            } catch (Exception ignored) {}
            startTreeScan(tree);
        }
    }

    private void startMediaScan() {
        setScanning(true, getString(R.string.scanning_media));
        executor.execute(() -> {
            ScanResult result = new MediaScanner(this).scan();
            ScanStore.latest = result;
            ScanStore.completed = true;
            ScanStore.completedAt = System.currentTimeMillis();
            ScanStore.accessNote = hasFullMediaPermission()
                    ? getString(R.string.full_media_access)
                    : getString(R.string.partial_media_access);

            runOnUiThread(() -> finishScan(result, ScanStore.accessNote));
        });
    }

    private void startTreeScan(Uri tree) {
        setScanning(true, getString(R.string.scanning_storage));
        executor.execute(() -> {
            ScanResult result = new StorageTreeScanner(this).scan(tree);
            ScanStore.latest = result;
            ScanStore.completed = true;
            ScanStore.completedAt = System.currentTimeMillis();
            ScanStore.accessNote = getString(R.string.folder_scan_access);

            runOnUiThread(() -> finishScan(result, ScanStore.accessNote));
        });
    }

    private void setScanning(boolean scanning, String message) {
        scanButton.setEnabled(!scanning);
        folderScanButton.setEnabled(!scanning);
        statusText.setText(message);
    }

    private void finishScan(ScanResult result, String accessNote) {
        scanButton.setEnabled(true);
        folderScanButton.setEnabled(true);
        long reviewBytes = totalSize(result.duplicates)
                + totalSize(result.similarImages)
                + totalSize(result.screenshots)
                + totalSize(result.largeFiles)
                + totalSize(result.apkFiles);

        if (result.all.isEmpty() && result.warning != null && !result.warning.isEmpty()) {
            statusText.setText(getString(R.string.scan_access_problem, accessNote, result.warning));
        } else if (result.all.isEmpty()) {
            statusText.setText(getString(R.string.scan_completed_empty, accessNote));
        } else {
            statusText.setText(getString(
                    R.string.scan_complete_summary,
                    result.all.size(), FormatUtils.bytes(reviewBytes), accessNote));
        }

        renderCategories(result);
        updateStorage();
    }

    private void renderScanState() {
        if (ScanStore.completed) {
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
        long size = 0;
        for (MediaItem item : list) size += Math.max(0, item.size);
        return size;
    }

    private void renderCategories(ScanResult result) {
        categoryContainer.removeAllViews();
        addCategory("duplicates", R.string.duplicates, R.string.duplicates_desc, result.duplicates);
        addCategory("similar", R.string.similar_images, R.string.similar_images_desc, result.similarImages);
        addCategory("screenshots", R.string.screenshots, R.string.screenshots_desc, result.screenshots);
        addCategory("large", R.string.large_files, R.string.large_files_desc, result.largeFiles);
        addCategory("downloads", R.string.downloads, R.string.downloads_desc, result.downloads);
        addCategory("apk", R.string.apk_files, R.string.apk_files_desc, result.apkFiles);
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
        title.setTypeface(null, 1);

        TextView count = new TextView(this);
        count.setText(items.size() + " • " + FormatUtils.bytes(totalSize(items)));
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
                        this, R.string.no_matching_after_scan,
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
