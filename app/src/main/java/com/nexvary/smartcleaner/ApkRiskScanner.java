package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Static, offline APK risk scan. It is not a replacement for a full antivirus sandbox. */
public final class ApkRiskScanner {
    private final Context context;
    private static final Set<String> HIGH = new HashSet<>(Arrays.asList(
            "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.BIND_ACCESSIBILITY_SERVICE", "android.permission.READ_SMS", "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS", "android.permission.READ_CALL_LOG", "android.permission.WRITE_CALL_LOG",
            "android.permission.RECORD_AUDIO", "android.permission.CAMERA", "android.permission.READ_CONTACTS"));
    public ApkRiskScanner(Context c){context=c.getApplicationContext();}

    public ApkRiskResult scan(MediaItem item) {
        ApkRiskResult r=new ApkRiskResult(); r.name=item.name;
        File temp=null;
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            temp=File.createTempFile("nexvary_scan_", ".apk", context.getCacheDir());
            try(InputStream in=context.getContentResolver().openInputStream(item.uri); FileOutputStream out=new FileOutputStream(temp)){
                if(in==null) throw new IllegalStateException("Unreadable APK"); byte[] buf=new byte[65536]; int n; while((n=in.read(buf))!=-1){digest.update(buf,0,n);out.write(buf,0,n);}
            }
            r.sha256=hex(digest.digest());
            HashDatabase hashes=new HashDatabase(context);
            boolean empty=hashes.size()==0;
            if(hashes.contains(r.sha256)){r.score=100;r.reasons.add(context.getString(R.string.risk_match));}
            PackageManager pm=context.getPackageManager(); PackageInfo pi;
            if(Build.VERSION.SDK_INT>=33) pi=pm.getPackageArchiveInfo(temp.getAbsolutePath(), PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS|PackageManager.GET_SIGNING_CERTIFICATES));
            else pi=pm.getPackageArchiveInfo(temp.getAbsolutePath(), PackageManager.GET_PERMISSIONS|PackageManager.GET_SIGNATURES);
            if(pi==null){throw new java.io.IOException();}
            r.packageName=pi.packageName==null?"":pi.packageName;
            int dangerous=0; if(pi.requestedPermissions!=null) for(String p:pi.requestedPermissions){if(HIGH.contains(p)){dangerous++; r.reasons.add("Sensitive permission: "+shortName(p));}}
            r.score += Math.min(55, dangerous*9);
            Signature sig=null;
            if(Build.VERSION.SDK_INT>=28 && pi.signingInfo!=null){Signature[] a=pi.signingInfo.hasMultipleSigners()?pi.signingInfo.getApkContentsSigners():pi.signingInfo.getSigningCertificateHistory(); if(a!=null&&a.length>0)sig=a[0];}
            else if(pi.signatures!=null&&pi.signatures.length>0)sig=pi.signatures[0];
            if(sig==null){r.score+=30;r.reasons.add("No signing certificate detected");} else r.signerSha256=hex(MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()));
            String n=item.name.toLowerCase(Locale.ROOT); if(n.contains("mod")||n.contains("crack")||n.contains("patched")){r.score+=20;r.reasons.add("Filename suggests a modified package");}
            if(temp.length()<20*1024){r.score+=15;r.reasons.add("Unusually small APK package");}
            if(r.reasons.isEmpty()) r.reasons.add("No obvious static risk indicators found");
        if(empty)r.reasons.add(context.getString(R.string.risk_empty));
        } catch(Exception e){r.reasons.add(context.getString(R.string.risk_unknown));if(r.score==100)return finish(r);r.verdict="UNKNOWN";return r;}
        finally{if(temp!=null)temp.delete();}
        return finish(r);
    }
    private ApkRiskResult finish(ApkRiskResult r){if(r.score>=60)r.verdict="HIGH RISK";else if(r.score>=25)r.verdict="REVIEW";else r.verdict="LIMITED SIGNALS";return r;}
    private static String hex(byte[]b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.US,"%02x",x));return s.toString();}
    private static String shortName(String p){int i=p.lastIndexOf('.');return i<0?p:p.substring(i+1);}
}
