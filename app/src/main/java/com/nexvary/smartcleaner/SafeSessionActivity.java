package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import java.util.Date;

public class SafeSessionActivity extends BaseActivity {
    TextView state;
    private TextView timer,checks;
    private final Runnable tick=this::refresh;
    private boolean ar;
    private String t(String arabic,String english){return ar?arabic:english;}

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_safe_session);
        state=findViewById(R.id.safeSessionState);
        timer=findViewById(R.id.timer168);
        checks=findViewById(R.id.checks168);
        ar=UiPolish.arabic(state);
        findViewById(R.id.startSafeSession).setOnClickListener(v->{
            if(!SafeSessionStore.on(this))SafeSessionStore.set(this,true);
            review();
            refresh();
        });
        findViewById(R.id.endSafeSession).setOnClickListener(v->{SafeSessionStore.set(this,false);refresh();});
        findViewById(R.id.safeSessionChecklist).setOnClickListener(v->startActivity(new Intent(this,BankingSafetyActivity.class)));
        findViewById(R.id.duration168).setOnClickListener(v->duration());
    }

    @Override protected void onAuthorized(){review();refresh();}
    @Override protected void onPause(){timer.removeCallbacks(tick);super.onPause();}

    private void duration(){
        int[] options={5,15,30,60};
        String[] labels=new String[4];
        int current=0;
        for(int i=0;i<options.length;i++){
            labels[i]=getString(R.string.minutes168,options[i]);
            if(options[i]==SafeSessionStore.minutes(this))current=i;
        }
        new AlertDialog.Builder(this).setTitle(R.string.duration168)
            .setSingleChoiceItems(labels,current,(dialog,index)->{
                getSharedPreferences(SafeSessionStore.P,0).edit().putInt("minutes",options[index]).apply();
                dialog.dismiss();
                refresh();
            }).show();
    }

    void refresh(){
        timer.removeCallbacks(tick);
        long remaining=SafeSessionStore.left(this);
        long start=SafeSessionStore.at(this);
        boolean active=remaining>0;
        state.setText(active?R.string.safe_session_on:R.string.safe_session_off);
        state.setTextColor(getColor(R.color.electric_cyan));
        findViewById(R.id.startSafeSession).setEnabled(!active);
        findViewById(R.id.endSafeSession).setEnabled(active);
        if(active){
            long seconds=(remaining+999)/1000;
            timer.setText(getString(R.string.clock168,android.text.format.DateFormat.getTimeFormat(this)
                    .format(new Date(start)),seconds/60,seconds%60));
            timer.postDelayed(tick,Math.min(1000,remaining));
        }else{
            timer.setText(start==0?getString(R.string.minutes168,SafeSessionStore.minutes(this)):
                    getString(R.string.after168,SafeSessionStore.minutes(this)));
        }
    }

    interface Read {String get();}
    private void row(StringBuilder text,String name,Read check){
        String result;
        try{result=check.get();}
        catch(RuntimeException failure){result=getString(R.string.unknown168);}
        text.append(name).append(" · ").append(result).append("\n\n");
    }
    private void review(){
        StringBuilder text=new StringBuilder();
        String unknown=getString(R.string.unknown168);
        String attention=t("تحتاج مراجعة","Review needed");
        row(text,t("قفل الجهاز","Device lock"),()->getSystemService(KeyguardManager.class).isDeviceSecure()
                ?t("اجتاز الفحص","Passed"):t("خطر، لا يوجد قفل موثوق","Risk detected, secure lock missing"));
        row(text,t("إمكانية الوصول","Accessibility"),()->{
            String enabled=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if(enabled==null)return unknown;
            return enabled.isEmpty()?t("لا توجد خدمات ظاهرة","No visible services"):
                    attention+" · "+enabled.split(":").length;
        });
        row(text,t("تصحيح USB","USB debugging"),()->{
            int adb=Settings.Global.getInt(getContentResolver(),Settings.Global.ADB_ENABLED,-1);
            return adb<0?unknown:adb==1?attention:t("غير مفعل","Off");
        });
        row(text,t("الشبكة","Network"),()->{
            ConnectivityManager cm=getSystemService(ConnectivityManager.class);
            NetworkCapabilities network=cm.getNetworkCapabilities(cm.getActiveNetwork());
            if(network==null)return unknown;
            if(network.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL))
                return attention+t("، بوابة تسجيل دخول",", sign-in portal");
            return network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    ?t("الاتصال متاح. تعذّر التحقق من أمان الشبكة.","Connected. Network safety could not be verified."):unknown;
        });
        row(text,t("تصحيح أمان Android","Android security patch"),()->Build.VERSION.SECURITY_PATCH.isEmpty()?
                unknown:Build.VERSION.SECURITY_PATCH+" · "+t("راجع التحديثات","Check for updates"));
        row(text,t("مشاركة الشاشة والتحكم عن بعد","Screen sharing and remote control"),()->unknown);
        text.append(getString(R.string.advice168));
        checks.setText(text);
    }
}
