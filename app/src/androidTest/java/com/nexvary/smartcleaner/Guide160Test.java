package com.nexvary.smartcleaner;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.OutputStream;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/** Run on an empty internal emulator before loading any personal content. */
public class Guide160Test {
    private final JourneyTest lab = new JourneyTest();

    @Test public void packagedGuides() throws Exception {
        Map<String,String[]> guides=ToolGuide.read(lab.c);
        assertEquals(ToolRegistry.ALL.length,guides.size());
        for (ToolRegistry.Tool tool : ToolRegistry.ALL) {
            String[] text=guides.get(tool.id);
            assertTrue(tool.id,text[1].contains("|") && text[2].contains("|"));
            assertNotNull(tool.id,lab.c.getDrawable(tool.icon));
            assertNotNull(lab.c.getPackageManager().getActivityInfo(
                    new android.content.ComponentName(lab.c,tool.target),0));
        }
    }

    private void snapshot(Activity page,String name) throws Exception {
        lab.waitFor(name,page::hasWindowFocus);
        capture(name);
    }
    private void capture(String name) throws Exception {
        lab.test.waitForIdleSync();
        android.os.SystemClock.sleep(350);
        Bitmap bitmap=lab.test.getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        try (OutputStream output=lab.c.openFileOutput("contacts160-"+name+".png",0)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,output));
        } finally { bitmap.recycle(); }
    }

    @Test public void bilingualContacts() throws Exception {
        lab.setup();
        SharedPreferences prefs=lab.c.getSharedPreferences("file_hub",0);
        int original=prefs.getInt("appearance",-1);
        try {
            for(String language : new String[]{"ar","en"}) {
                lab.language(language);
                for(int mode : new int[]{1,2,3,0}) {
                    assertTrue(prefs.edit().putInt("appearance",mode).commit());
                    AboutActivity page=lab.open(AboutActivity.class,null);
                    try {
                        String key=language+mode;
                        snapshot(page,key+"top");
                        lab.test.runOnMainSync(()->{
                            assertEquals(language,page.getResources().getConfiguration().getLocales().get(0).getLanguage());
                            ImageView seal=page.findViewById(R.id.developerSeal);
                            assertNotNull(seal.getDrawable());
                            assertEquals(seal.getWidth(),seal.getHeight());
                            for(int id : new int[]{R.id.aboutWebsite,R.id.aboutNetwork,R.id.aboutEmail,
                                    R.id.aboutFacebook,R.id.aboutYouTube,R.id.aboutX}){
                                ViewGroup row=page.findViewById(id);
                                ViewGroup labels=(ViewGroup)row.getChildAt(1);
                                assertTrue(labels.getTop()>=0 && labels.getBottom()<=row.getHeight());
                                TextView link=(TextView)labels.getChildAt(1);
                                assertTrue(link.getWidth()>0 && link.getBottom()<=labels.getHeight());
                                assertTrue(link.getLineCount()>0);
                                assertEquals(0,link.getLayout().getEllipsisCount(link.getLineCount()-1));
                            }
                            View end=page.findViewById(R.id.aboutX);
                            end.requestRectangleOnScreen(new android.graphics.Rect(0,0,end.getWidth(),end.getHeight()),true);
                        });
                        snapshot(page,key+"links");
                    } finally { lab.close(page); }
                    AllInOneHubActivity home=lab.open(AllInOneHubActivity.class,null);
                    try {
                        snapshot(home,language+mode+"files");
                        if(mode==1 || mode==2) {
                            lab.test.runOnMainSync(()->{
                                View toggle=home.findViewById(R.id.contrast162);
                                assertEquals(home.getString(mode==1?R.string.dark162:R.string.light162),
                                        toggle.getContentDescription());
                                assertTrue(home.findViewById(R.id.dashboard162).performClick());
                                assertTrue(home.dashboard.window().isShowing());
                            });
                            lab.waitFor("dashboard",()->home.dashboard.window().getWindow().getDecorView().hasWindowFocus());
                            capture(language+mode+"dashboard");
                            lab.test.runOnMainSync(()->home.dashboard.dismiss());
                        }
                    }
                    finally { lab.close(home); }
                }
            }
        } finally {
            SharedPreferences.Editor restore=prefs.edit();
            if(original<0)restore.remove("appearance");else restore.putInt("appearance",original);
            assertTrue(restore.commit());
            lab.cleanup();
        }
    }
}
