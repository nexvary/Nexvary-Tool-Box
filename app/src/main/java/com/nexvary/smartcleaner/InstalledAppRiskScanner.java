package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.InstallSourceInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class InstalledAppRiskScanner {
    private final Context context;
    private final PackageManager pm;
    private final HashDatabase hashDb;

    public InstalledAppRiskScanner(Context context) {
        this.context = context;
        this.pm = context.getPackageManager();
        this.hashDb = new HashDatabase(context);
    }

    public List<InstalledAppRiskResult> scan() {
        Map<String, ApplicationInfo> unique = new HashMap<>();
        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(launcher, 0)) {
            if (ri.activityInfo != null && ri.activityInfo.applicationInfo != null) {
                unique.put(ri.activityInfo.applicationInfo.packageName, ri.activityInfo.applicationInfo);
            }
        }
        try {
            ApplicationInfo self = pm.getApplicationInfo(context.getPackageName(), 0);
            unique.put(self.packageName, self);
        } catch (Exception ignored) { }

        List<InstalledAppRiskResult> out = new ArrayList<>();
        for (ApplicationInfo ai : unique.values()) out.add(analyze(ai));
        out.sort(Comparator.comparingInt((InstalledAppRiskResult r) -> r.score).reversed()
                .thenComparing(r -> r.appName.toLowerCase(Locale.ROOT)));
        return out;
    }

    private InstalledAppRiskResult analyze(ApplicationInfo ai) {
        InstalledAppRiskResult r = new InstalledAppRiskResult();
        r.packageName = ai.packageName;
        r.appName = String.valueOf(pm.getApplicationLabel(ai));
        r.systemApp = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        File apk = new File(ai.sourceDir == null ? "" : ai.sourceDir);
        r.apkSize = apk.isFile() ? apk.length() : 0;
        r.sha256 = sha256(apk);
        r.hashMatched = hashDb.contains(r.sha256);
        if (r.hashMatched) {
            r.score = 100;
            r.reasons.add("SHA-256 matches local threat database");
        }

        r.installer = installerOf(ai.packageName);
        r.sideloaded = !r.systemApp && isSideload(r.installer);
        if (r.sideloaded) {
            r.score += 18;
            r.reasons.add("Installed outside a recognized app store");
        }

        try {
            PackageInfo pi = pm.getPackageInfo(ai.packageName, PackageManager.GET_PERMISSIONS);
            if (pi.requestedPermissions != null) {
                int dangerousCount = 0;
                for (String p : pi.requestedPermissions) {
                    int weight = permissionWeight(p);
                    if (weight > 0) {
                        dangerousCount++;
                        r.score += weight;
                        if (r.reasons.size() < 7) r.reasons.add(shortPermission(p));
                    }
                }
                if (dangerousCount >= 6) {
                    r.score += 10;
                    r.reasons.add("Requests many sensitive permissions");
                }
            }
        } catch (Exception e) {
            r.reasons.add("Permission metadata unavailable");
        }

        String lower = r.appName.toLowerCase(Locale.ROOT) + " " + r.packageName.toLowerCase(Locale.ROOT);
        if (!r.systemApp && (lower.contains("mod") || lower.contains("crack") || lower.contains("patch") || lower.contains("hack"))) {
            r.score += 22;
            r.reasons.add("Package/name contains modification indicators");
        }

        if (r.systemApp) r.score = Math.max(0, r.score - 12);
        r.score = Math.min(100, Math.max(0, r.score));
        if (r.reasons.isEmpty()) r.reasons.add("No strong static risk indicators found");
        return r;
    }

    private String installerOf(String pkg) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                InstallSourceInfo i = pm.getInstallSourceInfo(pkg);
                String s = i.getInstallingPackageName();
                return s == null ? "unknown" : s;
            }
            String s = pm.getInstallerPackageName(pkg);
            return s == null ? "unknown" : s;
        } catch (Exception e) { return "unknown"; }
    }

    private boolean isSideload(String installer) {
        if (installer == null || installer.equals("unknown")) return true;
        String s = installer.toLowerCase(Locale.ROOT);
        return !(s.contains("vending") || s.contains("google") || s.contains("galaxy") ||
                s.contains("samsung") || s.contains("amazon") || s.contains("huawei") ||
                s.contains("xiaomi") || s.contains("oppo") || s.contains("heytap") || s.contains("fdroid"));
    }

    private int permissionWeight(String p) {
        if (p == null) return 0;
        if (p.equals("android.permission.REQUEST_INSTALL_PACKAGES")) return 16;
        if (p.equals("android.permission.SYSTEM_ALERT_WINDOW")) return 16;
        if (p.equals("android.permission.READ_SMS") || p.equals("android.permission.RECEIVE_SMS") || p.equals("android.permission.SEND_SMS")) return 14;
        if (p.equals("android.permission.READ_CALL_LOG") || p.equals("android.permission.WRITE_CALL_LOG")) return 14;
        if (p.equals("android.permission.RECORD_AUDIO")) return 8;
        if (p.equals("android.permission.CAMERA")) return 6;
        if (p.equals("android.permission.READ_CONTACTS") || p.equals("android.permission.WRITE_CONTACTS")) return 7;
        if (p.equals("android.permission.ACCESS_FINE_LOCATION") || p.equals("android.permission.ACCESS_COARSE_LOCATION")) return 5;
        if (p.equals("android.permission.READ_PHONE_STATE")) return 5;
        return 0;
    }

    private String shortPermission(String p) {
        int i = p.lastIndexOf('.');
        return "Sensitive permission: " + (i >= 0 ? p.substring(i + 1) : p);
    }

    private String sha256(File f) {
        if (f == null || !f.isFile()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
}
