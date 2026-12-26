package com.nexvary.smartcleaner;

import android.app.*;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;
import androidx.test.platform.app.InstrumentationRegistry;

/** Explicit opt-in, isolated lab only. Pauses allow Android to settle between UI operations. */
public class Duration158Test {
    @Test public void endurance()throws Exception{
        String choice=InstrumentationRegistry.getArguments().getString("soak158","");
        Assume.assumeTrue(choice.equals("2h")||choice.equals("8h")||choice.equals("smoke")||choice.equals("ui159"));
        long duration=choice.equals("2h")?7200000L:choice.equals("8h")?28800000L:choice.equals("ui159")?600000L:15000L;
        JourneyTest j=new JourneyTest();
        j.setup();
        AllInOneHubActivity a=j.open(AllInOneHubActivity.class,null);
        String[] ids={"file_vault","qr_payload_analyzer","link_scanner","qr_generator","password_generator"};
        int rounds=0,vaults=0;
        long start=SystemClock.elapsedRealtime(),last=start-60000;
        try(PrintWriter w=new PrintWriter(j.c.openFileOutput("duration158.tsv",0))){
            w.println("elapsed_ms\treturns\tvaults\tpss_kib\tjava_bytes\tnative_bytes\tfd_count");
            while(true){
                ToolRegistry.Tool t=ToolRegistry.find(ids[rounds%ids.length]);
                final boolean ar=rounds%2==0;
                Activity next=j.follow(t.target.asSubclass(Activity.class),()->{
                    EditText search=a.findViewById(R.id.toolSearch);
                    search.setText(t.label(ar));
                    View result=a.findViewById(R.id.toolResults).findViewWithTag(t.id);
                    assertNotNull(t.id,result);
                    assertTrue(result.performClick());
                });
                j.waitFor("destination",next::hasWindowFocus);
                if(next instanceof FileVaultActivity){
                    FileVaultActivity v=(FileVaultActivity)next;
                    j.waitFor("vault names",()->{
                        if(v.list.getChildCount()==0)return false;
                        for(int k=0;k<v.list.getChildCount();k++){
                            CharSequence name=((TextView)v.list.getChildAt(k)).getText();
                            if(v.getString(R.string.working).contentEquals(name))return false;
                            assertFalse(v.getString(R.string.open_failed).contentEquals(name));
                        }
                        return true;
                    });
                    vaults++;
                }
                j.test.runOnMainSync(()->{
                    if(next instanceof QrPayloadAnalyzerActivity){
                        QrPayloadAnalyzerActivity q=(QrPayloadAnalyzerActivity)next;
                        q.input.setText("https://example.org/158");
                        q.findViewById(R.id.analyzeQrPayload).performClick();
                        assertTrue(q.out.getText().toString().contains("example.org"));
                    }
                    next.onBackPressed();
                });
                j.waitFor("return",a::hasWindowFocus);
                rounds++;
                long now=SystemClock.elapsedRealtime();
                if(now-last>=60000||now-start>=duration){
                    String[] fd=new File("/proc/self/fd").list();
                    Runtime r=Runtime.getRuntime();
                    String row=(now-start)+"\t"+rounds+"\t"+vaults+"\t"+Debug.getPss()+"\t"+(r.totalMemory()-r.freeMemory())+"\t"+Debug.getNativeHeapAllocatedSize()+"\t"+(fd==null?-1:fd.length);
                    w.println(row);w.flush();
                    Bundle b=new Bundle();b.putString("sample158",row);j.test.sendStatus(2,b);last=now;
                }
                if(now-start>=duration)break;
                SystemClock.sleep(400);
            }
            assertTrue(rounds>0);
        }finally{j.test.runOnMainSync(a::finish);j.cleanup();}
    }
}
