package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;

/** Explicit opt-in on a dedicated empty lab. No production accounts or files. */
public class Long159Test {
    final Flow159Test test=new Flow159Test();
    final JourneyTest j=test.lab;
    final Instrumentation i=j.test;
    final Context c=j.c;
    private String fixturePin;
    private void enroll()throws Exception{
        assertTrue(c.getPackageName().endsWith(".internal"));
        assertFalse(PasscodeStore.configured(c));
        fixturePin=Integer.toString(10000000+new java.security.SecureRandom().nextInt(90000000));
        PasscodeStore.setup(c,fixturePin);
    }
    private void unlock(){
        assertFalse(SessionGuard.unlocked);
        LockActivity page=(LockActivity)i.startActivitySync(new Intent(c,LockActivity.class)
                .setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        j.waitFor("lock focus",page::hasWindowFocus);
        i.runOnMainSync(()->{
            ((EditText)page.findViewById(R.id.lockPin)).setText("0");
            page.findViewById(R.id.lockPrimary).performClick();
            assertFalse(SessionGuard.unlocked);
        });
        test.flow.home=j.follow(AllInOneHubActivity.class,()->{
            ((EditText)page.findViewById(R.id.lockPin)).setText(fixturePin);
            assertTrue(page.findViewById(R.id.lockPrimary).performClick());
        });
        j.waitFor("unlocked",test.flow.home::hasWindowFocus);
        assertTrue(SessionGuard.unlocked);
    }
    private void lock(){
        i.runOnMainSync(()->{SessionGuard.unlocked=false;test.flow.home.finishAffinity();});
        j.waitFor("closed hub",test.flow.home::isDestroyed);
    }
    @Test public void afterUpgrade()throws Exception{
        Assume.assumeTrue("yes".equals(InstrumentationRegistry.getArguments().getString("upgrade")));
        j.setup();enroll();unlock();
        try{test.vaultRoundTrip();}finally{j.cleanup();lock();}
    }
    private long started;
    private int operations;
    private PrintWriter report;
    private void record(String name,int failures){
        Runtime r=Runtime.getRuntime();
        String[] fd=new File("/proc/self/fd").list(),cache=c.getCacheDir().list();
        String row=System.currentTimeMillis()+","+ (SystemClock.elapsedRealtime()-started)+","+name+","+operations+","+failures+","
            +Debug.getPss()+","+(r.totalMemory()-r.freeMemory())+","+Debug.getNativeHeapAllocatedSize()+","
            +android.os.Process.getElapsedCpuTime()+","+Thread.getAllStackTraces().size()+","+(fd==null?-1:fd.length)+","
            +(cache==null?-1:cache.length)+","+android.os.Process.myPid();
        report.println(row);report.flush();assertFalse(report.checkError());
        Bundle b=new Bundle();b.putString("sample159",row);i.sendStatus(2,b);
    }
    @Test public void eightHours()throws Exception{
        Assume.assumeTrue("8h".equals(InstrumentationRegistry.getArguments().getString("soak159")));
        j.setup();enroll();
        try(PrintWriter output=new PrintWriter(c.openFileOutput("duration159.csv",0))){
            report=output;
            report.println("epoch_ms,elapsed_ms,operation,completed,failures,pss_kib,heap_bytes,native_bytes,cpu_ms,threads,fd_count,cache_entries,pid");
            started=SystemClock.elapsedRealtime();record("begin",0);
            try{
                while(SystemClock.elapsedRealtime()-started<28800000L){
                    unlock();
                    test.session();test.messages();
                    i.runOnMainSync(()->{
                        AllInOneHubActivity a=test.flow.home;
                        for(int k=0;k<5;k++){a.select(k);assertEquals(k,a.tab);}
                        EditText search=a.findViewById(R.id.toolSearch);
                        search.setText("PDF");
                        assertNotNull(a.findViewById(R.id.toolResults).findViewWithTag("pdf_text_search"));
                        search.setText("");
                    });
                    operations++;record("tabs_search_session",0);
                    test.vaultRoundTrip();j.cleanup();lock();
                    operations++;record("vault_round_trip_lock",0);
                    Integrity157Test tools=new Integrity157Test();tools.isolate();
                    try{
                        tools.archiveAndCache();
                        File image=ImageBatch.convert(c,tools.fixture("test.png"),tools.dir,64,Bitmap.CompressFormat.PNG,100,"png");
                        Bitmap result=BitmapFactory.decodeFile(image.getPath());assertNotNull(result);result.recycle();
                        operations++;record("archive_image",0);
                        PdfSession pdf=new PdfSession(tools.fixture("mixed157.pdf"));
                        try{
                            PdfSession.Metrics m=new PdfSession.Metrics();
                            pdf.run(c,"nexvary",s->{},m);assertTrue(m.count>0);
                        }finally{pdf.close();}
                        operations++;record("pdf",0);
                        DeviceTest media=new DeviceTest();media.setup();
                        try{media.audio();}finally{media.clean();}
                        operations++;record("audio",0);
                    }finally{tools.cleanup();}
                    SystemClock.sleep(2500);
                }
                record("complete",0);
            }catch(Exception|AssertionError ex){record("failed",1);throw ex;}
        }
    }
}
