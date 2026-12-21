package com.nexvary.smartcleaner;

import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Only on an isolated internal emulator with synthetic preferences. */
public class Menu157Test {
    @Test public void clearOnlyHistory(){
        JourneyTest lab=new JourneyTest();
        lab.setup();
        SharedPreferences p=lab.c.getSharedPreferences("file_hub",0);
        Map<String,?> before=p.getAll();
        Set<String> favorites=FileHubStore.fav(lab.c);
        AllInOneHubActivity a=lab.open(AllInOneHubActivity.class,null);
        try{
            lab.test.runOnMainSync(()->{
                p.edit().putInt("hits.fixture157",7).putString("recent","content://example/157|ملف.pdf").apply();
                a.findViewById(R.id.options).performClick();
                ViewGroup box=(ViewGroup)a.options.findViewById(R.id.hubExit).getParent();
                CheckBox check=(CheckBox)box.getChildAt(0);
                boolean old=check.isChecked();
                check.performClick();
                assertEquals(!old,p.getBoolean("frequency",old));
                assertTrue(box.getChildAt(3).performClick());
                assertTrue(FileHubStore.recent(a).isEmpty());
                assertFalse(p.contains("hits.fixture157"));
                assertEquals(favorites,FileHubStore.fav(a));
                assertEquals(before.get("ui_language"),p.getAll().get("ui_language"));
                assertFalse(a.options.isShowing());
            });
        }finally{
            SharedPreferences.Editor restore=p.edit().remove("hits.fixture157").remove("frequency").remove("recent");
            if(before.containsKey("frequency"))restore.putBoolean("frequency",(Boolean)before.get("frequency"));
            if(before.containsKey("recent"))restore.putString("recent",(String)before.get("recent"));
            for(String k:before.keySet())if(k.startsWith("hits."))restore.putInt(k,(Integer)before.get(k));
            assertTrue(restore.commit());
            lab.close(a);lab.cleanup();
        }
    }
}
