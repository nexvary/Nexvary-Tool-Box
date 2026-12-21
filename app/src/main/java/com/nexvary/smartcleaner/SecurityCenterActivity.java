package com.nexvary.smartcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SecurityCenterActivity extends BaseActivity {
    private static final int REQ_HASH_FILE = 4201;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout results;
    private TextView summary;
    private TextView hashStatus;
    private TextView history;
    private Button scan;
    private HashDatabase hashDb;
    private SecurityHistoryStore historyStore;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_security_center);
        results = findViewById(R.id.securityResults);
        summary = findViewById(R.id.securitySummary);
        hashStatus = findViewById(R.id.hashStatus);
        history = findViewById(R.id.securityHistory);
        scan = findViewById(R.id.scanInstalledAppsButton);
        hashDb = new HashDatabase(this);
        historyStore = new SecurityHistoryStore(this);

        scan.setOnClickListener(v -> scanInstalledApps());
        findViewById(R.id.importHashButton).setOnClickListener(v -> chooseHashFile());
        findViewById(R.id.clearHashButton).setOnClickListener(v -> {
            hashDb.clear();
            refreshHashStatus();
        });
        findViewById(R.id.usageSettingsButton).setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        refreshHashStatus();
        refreshHistory();
    }

    private void scanInstalledApps() {
        scan.setEnabled(false);
        summary.setText(R.string.security_scanning_apps);
        results.removeAllViews();
        executor.execute(() -> {
            List<InstalledAppRiskResult> list = new InstalledAppRiskScanner(this).scan();
            int high = 0, review = 0;
            for (InstalledAppRiskResult r : list) {
                if ("HIGH".equals(r.level())) high++;
                else if ("REVIEW".equals(r.level())) review++;
            }
            final int fh = high, fr = review;
            historyStore.add(list.size(), high, review);
            runOnUiThread(() -> {
                scan.setEnabled(true);
                summary.setText(getString(R.string.security_apps_summary, list.size(), fh, fr));
                for (InstalledAppRiskResult r : list) addResult(r);
                refreshHistory();
            });
        });
    }

    private void addResult(InstalledAppRiskResult r) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundResource(R.drawable.bg_panel);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(getString(R.string.vendor157,r.appName,getString(levelRes(r.level())),r.score));
        title.setTextColor(getColor(levelColor(r.level())));
        title.setTextSize(15);
        title.setTypeface(null,android.graphics.Typeface.BOLD);
        card.addView(title);

        TextView meta = new TextView(this);
        String source = r.systemApp ? getString(R.string.system_app) : (r.sideloaded ? getString(R.string.sideloaded_app) : getString(R.string.store_installed_app));
        meta.setText(getString(R.string.lines157,r.packageName,getString(R.string.pair157,getString(R.string.install_source),r.installer),source,FormatUtils.bytes(r.apkSize)));
        meta.setTextColor(getColor(R.color.muted));
        meta.setTextSize(12);
        meta.setPadding(0, dp(5), 0, 0);
        card.addView(meta);

        TextView reasons = new TextView(this);
        StringBuilder sb = new StringBuilder();
        for (String reason : r.reasons) sb.append("• ").append(reason).append('\n');
        if (r.sha256 != null && !r.sha256.isEmpty()) sb.append("SHA-256: ").append(r.sha256);
        reasons.setText(sb.toString().trim());
        reasons.setTextColor(getColor(R.color.silver));
        reasons.setTextSize(12);
        reasons.setPadding(0, dp(7), 0, 0);
        card.addView(reasons);

        card.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + r.packageName));
            startActivity(i);
        });
        results.addView(card);
    }

    private int levelRes(String level) {
        if ("HIGH".equals(level)) return R.string.high_risk;
        if ("REVIEW".equals(level)) return R.string.review_risk;
        return R.string.low_risk;
    }

    private int levelColor(String level) {
        if ("HIGH".equals(level)) return R.color.danger;
        if ("REVIEW".equals(level)) return R.color.warning;
        return R.color.success;
    }

    private void chooseHashFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/*");
        startActivityForResult(i, REQ_HASH_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_HASH_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            executor.execute(() -> {
                int added = 0;
                try (BufferedReader br = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri)))) {
                    StringBuilder text = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) text.append(line).append('\n');
                    added = hashDb.importText(text.toString());
                } catch (Exception ignored) { }
                final int count = added;
                runOnUiThread(() -> {
                    refreshHashStatus();
                    summary.setText(getString(R.string.hash_imported, count));
                });
            });
        }
    }

    private void refreshHashStatus() {
        hashStatus.setText(getString(R.string.hash_db_status, hashDb.size()));
    }

    private void refreshHistory() {
        List<String> lines = historyStore.lines();
        if (lines.isEmpty()) {
            history.setText(R.string.no_security_history);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String line : lines) sb.append("• ").append(line).append('\n');
        history.setText(sb.toString().trim());
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
