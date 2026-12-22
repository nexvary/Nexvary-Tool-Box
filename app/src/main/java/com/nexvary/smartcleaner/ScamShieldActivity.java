package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.*;

public class ScamShieldActivity extends BaseActivity {
    private TextView scoreText, findingsText, bankStatusText;
    private LinearLayout appsContainer;
    private final Set<String> riskyPerms = new HashSet<>(Arrays.asList(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CONTACTS",
            "android.permission.RECORD_AUDIO"
    ));

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_scam_shield);
        scoreText=findViewById(R.id.scamScore);
        findingsText=findViewById(R.id.scamFindings);
        bankStatusText=findViewById(R.id.bankStatus);
        appsContainer=findViewById(R.id.riskyApps);
        findViewById(R.id.scanScamButton).setOnClickListener(v -> scan());
        findViewById(R.id.overlaySettings).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)));
        findViewById(R.id.accessibilitySettings).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        findViewById(R.id.bankProtectionButton).setOnClickListener(v -> showBankProtectionInfo());
        findViewById(R.id.linkScannerButton).setOnClickListener(v -> startActivity(new Intent(this, LinkScannerActivity.class)));
    }
    @Override protected void onAuthorized(){scan();}

    private void showBankProtectionInfo() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.bank_protection)
                .setMessage(R.string.bank_no_access_full)
                .setPositiveButton(R.string.ok,null).show();
    }

    private boolean scanning;
    private void scan() {
        if(scanning)return;
        scanning=true;
        appsContainer.removeAllViews();
        scoreText.setText(R.string.working);
        findingsText.setText(R.string.visible_scope158);
        new Thread(()->{
            try{inspectVisible();}
            catch(RuntimeException unavailable){
                runOnUiThread(()->{if(!isDestroyed())scoreText.setText(R.string.open_failed);});
            }finally{runOnUiThread(()->scanning=false);}
        },"visible-inspection").start();
    }
    // Deliberately inspect only packages visible to this caller. No QUERY_ALL_PACKAGES.
    @android.annotation.SuppressLint("QueryPermissionsNeeded")
    private void inspectVisible() {
        int risk=0;
        List<String> findings=new ArrayList<>();
        findings.add(getString(R.string.visible_scope158));
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (!TextUtils.isEmpty(enabled)) {
            findings.add(getString(R.string.accessibility_active));
            risk += 15;
        }

        PackageManager pm=getPackageManager();
        List<PackageInfo> packages=pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);

        int suspiciousApps=0;
        for(PackageInfo pi: packages){
            if(isDestroyed())return;
            if(pi.packageName.equals(getPackageName())) continue;
            ApplicationInfo ai=pi.applicationInfo;
            if(ai==null || (ai.flags & ApplicationInfo.FLAG_SYSTEM)!=0) continue;
            int appRisk=0;
            List<String> reasons=new ArrayList<>();
            if(pi.requestedPermissions!=null){
                for(String p:pi.requestedPermissions){
                    if(riskyPerms.contains(p)){ appRisk+=8; reasons.add(shortPerm(p)); }
                }
            }
            String installer=null;
            try { installer=pm.getInstallerPackageName(pi.packageName); } catch(Exception ignored){}
            if(installer==null){ appRisk+=12; reasons.add(getString(R.string.possible_sideload)); }
            String name=String.valueOf(pm.getApplicationLabel(ai)).toLowerCase(Locale.ROOT);
            if(name.contains("anydesk")||name.contains("teamviewer")||name.contains("remote")||name.contains("rustdesk")){
                appRisk+=30; reasons.add(getString(R.string.remote_access_indicator));
            }
            if(appRisk>=24){
                suspiciousApps++;
                risk += Math.min(12, appRisk/4);
                String label=pm.getApplicationLabel(ai).toString();
                int points=appRisk;
                runOnUiThread(()->{if(!isDestroyed())addAppRow(label,pi.packageName,points,reasons);});
            }
        }
        if(suspiciousApps>0) findings.add(getString(R.string.suspicious_apps_found, suspiciousApps));
        else findings.add(getString(R.string.no_high_scam_indicators));

        int value=Math.min(100,risk);
        runOnUiThread(()->{if(isDestroyed())return;
        scoreText.setText(getString(R.string.scam_score, 100-value));
        findingsText.setText(join(findings));
        bankStatusText.setText(R.string.bank_no_access_short);});
    }

    private void addAppRow(String label,String pkg,int score,List<String> reasons){
        TextView t=new TextView(this);
        t.setText(getString(R.string.lines157,label,pkg,getString(R.string.risk_score,score),join(reasons)));
        t.setTextColor(getColor(R.color.white));
        t.setTextSize(14);
        t.setPadding(18,16,18,16);
        t.setBackgroundResource(R.drawable.bg_chip);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,0,0,10); t.setLayoutParams(lp);
        t.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:"+pkg))));
        appsContainer.addView(t);
    }
    private String shortPerm(String p){ int i=p.lastIndexOf('.'); return i>=0?p.substring(i+1):p; }
    private String join(List<String> xs){ return TextUtils.join(" • ",xs); }
}