package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.provider.Settings;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Capture outside intents in-process. Never dial, transmit or change settings. */
public class External159Test {
    final Flow159Test h=new Flow159Test();
    @Before public void start(){h.setup();}
    @After public void finish(){h.finish();}
    void inspect(Activity a,int id,String action,String data,boolean missing){
        List<Intent> sent=new ArrayList<>();
        Instrumentation.ActivityMonitor monitor=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                sent.add(new Intent(intent));
                if(missing&&sent.size()==1)throw new ActivityNotFoundException();
                return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
            }
        };
        h.i.addMonitor(monitor);
        try{
            for(int n=0;n<2;n++){
                h.click(a,id);h.i.waitForIdleSync();
                assertFalse(a.isFinishing());assertEquals(n+1,sent.size());
                Intent entry=sent.get(n);
                assertEquals(action,entry.getAction());assertEquals(data,entry.getDataString());
                assertNull(entry.getClipData());assertNull(entry.getExtras());
                assertEquals(0,entry.getFlags()&3);
            }
        }finally{h.i.removeMonitor(monitor);}
    }
    @Test public void about(){
        AboutActivity a=h.lab.open(AboutActivity.class,null);
        try{
            inspect(a,R.id.aboutWebsite,Intent.ACTION_VIEW,"https://nexvary.com/",true);
            inspect(a,R.id.aboutNetwork,Intent.ACTION_VIEW,"https://nexvary.net/",true);
            inspect(a,R.id.aboutFacebook,Intent.ACTION_VIEW,"https://www.facebook.com/share/14p9krEn5ij/",true);
            inspect(a,R.id.aboutYouTube,Intent.ACTION_VIEW,"https://www.youtube.com/@NexvaryInc",true);
            inspect(a,R.id.aboutX,Intent.ACTION_VIEW,"https://x.com/Nexvary",true);
            inspect(a,R.id.aboutEmail,Intent.ACTION_VIEW,"mailto:info@nexvary.com",true);
        }finally{h.lab.close(a);}
    }
    @Test public void settings(){
        BankingSafetyActivity bank=h.flow.card(BankingSafetyActivity.class,"banking_safety");
        try{
            inspect(bank,R.id.openAccessibility,Settings.ACTION_ACCESSIBILITY_SETTINGS,null,false);
            inspect(bank,R.id.openOverlay,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,null,false);
            inspect(bank,R.id.openInstallSources,Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,"package:"+h.c.getPackageName(),false);
        }finally{h.lab.close(bank);}
        ScamShieldActivity shield=h.flow.card(ScamShieldActivity.class,"scam_shield");
        try{
            inspect(shield,R.id.accessibilitySettings,Settings.ACTION_ACCESSIBILITY_SETTINGS,null,false);
            inspect(shield,R.id.overlaySettings,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,null,false);
            h.click(shield,R.id.bankProtectionButton);
            h.lab.waitFor("bank dialog",()->!shield.hasWindowFocus());
            String expected=shield.getString(R.string.bank_no_access_full);
            // Accessibility queries must not block the application's main looper.
            long deadline=android.os.SystemClock.elapsedRealtime()+h.lab.waitBudget();
            boolean found=false;
            do{
                android.view.accessibility.AccessibilityNodeInfo root=h.i.getUiAutomation().getRootInActiveWindow();
                if(root!=null && root.getPackageName()!=null
                        && h.c.getPackageName().contentEquals(root.getPackageName())
                        && !root.findAccessibilityNodeInfosByText(expected).isEmpty()){
                    found=true;
                    break;
                }
                android.os.SystemClock.sleep(150);
            }while(android.os.SystemClock.elapsedRealtime()<deadline);
            assertTrue("Missing bank protection information in active app dialog",found);
            h.i.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            h.lab.waitFor("dialog dismissed",shield::hasWindowFocus);
            LinkScannerActivity l=h.lab.follow(LinkScannerActivity.class,()->shield.findViewById(R.id.linkScannerButton).performClick());
            h.lab.close(l);
        }finally{h.lab.close(shield);}
        AppsAnalyzerActivity apps=h.flow.card(AppsAnalyzerActivity.class,"apps_analyzer");
        try{inspect(apps,R.id.usageAccessButton,Settings.ACTION_USAGE_ACCESS_SETTINGS,null,true);}
        finally{h.lab.close(apps);}
    }
}
