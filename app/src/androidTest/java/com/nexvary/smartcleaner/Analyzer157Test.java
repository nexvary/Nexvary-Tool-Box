package com.nexvary.smartcleaner;

import android.content.Intent;
import android.widget.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Analyzer157Test {
    @Test public void cancelAndReopen(){
        JourneyTest lab=new JourneyTest();lab.setup();
        AppsAnalyzerActivity first=lab.fromCard(AppsAnalyzerActivity.class,"apps_analyzer",null);
        lab.close(first);
        AppsAnalyzerActivity a=lab.fromCard(AppsAnalyzerActivity.class,"apps_analyzer",null);
        try{
            Set<String> expected=new HashSet<>();
            for(var info:a.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
                expected.add(info.activityInfo.applicationInfo.packageName);
            }
            assertFalse(expected.isEmpty());
            LinearLayout box=a.findViewById(R.id.appsContainer);
            lab.waitFor("complete launcher rows",()->box.getChildCount()==expected.size()&&box.getChildAt(0) instanceof LinearLayout);
            lab.test.runOnMainSync(()->{
                for(int j=0;j<box.getChildCount();j++){
                    LinearLayout card=(LinearLayout)box.getChildAt(j);
                    String detail=((TextView)card.getChildAt(1)).getText().toString();
                    assertTrue(expected.remove(detail.split("\n")[0].trim()));
                }
                assertTrue(expected.isEmpty());
            });
        }finally{lab.close(a);lab.cleanup();}
    }
}
