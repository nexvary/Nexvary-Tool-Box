package com.nexvary.smartcleaner;
import android.os.SystemClock;
import android.net.Uri;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Pdf158Test {
    final Integrity157Test lab=new Integrity157Test();
    @Before public void setup()throws Exception{lab.isolate();}
    @After public void discard(){lab.cleanup();}
    String check(PdfSession s,String query,int pages,int hits,boolean cached)throws Exception{
        PdfSession.Metrics m=new PdfSession.Metrics();
        long t=SystemClock.elapsedRealtime();
        String result=s.run(lab.c,query,partial->{assertFalse(partial.isEmpty());},m);
        long elapsed=SystemClock.elapsedRealtime()-t;
        String stats="PDF158 "+m.engine+" "+m.pages+" "+m.count+" "+m.open+" "+m.parse+" "+m.extract+" "+m.lookup+" "+m.first+" "+elapsed;
        android.os.Bundle b=new android.os.Bundle();b.putString("timing",stats);lab.i.sendStatus(2,b);
        assertEquals(stats,pages,m.pages);
        assertEquals(stats,hits,m.count);
        assertEquals(cached,m.cached);
        return result;
    }
    @Test public void pagePositionsAndRepeat()throws Exception{
        for(int n:new int[]{10,25,32,50,100,250,500}){
            PdfSession s=new PdfSession(lab.fixture("pages"+n+".pdf"));
            String out=check(s,"SUNRISE",n,(n+6)/7,false);
            for(int p=1;p<=n;p+=7)assertTrue(out.contains(lab.c.getString(R.string.page158,p)+" · "));
            check(s,"nexvary",n,n,true);
            check(s,"missing",n,0,true);
            s.close();
            try{s.run(lab.c,"x",ignored->{},new PdfSession.Metrics());fail();}
            catch(InterruptedIOException expected){}
        }
    }
    @Test public void replacementAtSameUri()throws Exception{
        Uri uri=lab.fixture("pages10.pdf");
        PdfSession s=new PdfSession(uri);
        check(s,"sunrise",10,2,false);
        try(InputStream src=lab.i.getContext().getAssets().open("pages25.pdf");
            OutputStream dst=new FileOutputStream(new File(uri.getPath()))){ArchiveIO.copy(src,dst,2000000);}
        check(s,"sunrise",25,4,false);
        check(s,"sunrise",25,4,true);
        s.close();
    }
    @Test public void languagesAndScan()throws Exception{
        PdfSession s=new PdfSession(lab.fixture("bilingual158.pdf"));
        check(s,"NEXVARY",1,1,false);
        check(s,"مرحبا",1,1,true);
        s.close();
        assertEquals(lab.c.getString(R.string.no_layer158),check(new PdfSession(lab.fixture("scan158.pdf")),"text",1,0,false));
    }
    @Test public void mixedAndSuperseded()throws Exception{
        for(int sample=0;sample<10;sample++) mixedSample();
    }
    private void mixedSample()throws Exception{
        JourneyTest j=new JourneyTest();
        Uri uri=lab.fixture("mixed157.pdf");
        PdfTextSearchActivity p=j.open(PdfTextSearchActivity.class,null);
        try{
            long start=SystemClock.elapsedRealtime();
            j.test.runOnMainSync(()->{
                p.uri=uri;p.query.setText("nexvary");p.findViewById(R.id.runPdfSearch).performClick();
                assertEquals(p.getString(R.string.working),p.out.getText().toString());
            });
            j.waitFor("first preview",()->p.out.getText().toString().contains("NEXVARY"));
            long first=SystemClock.elapsedRealtime()-start;
            j.waitFor("complete",()->p.metrics!=null);
            long total=SystemClock.elapsedRealtime()-start;
            android.os.Bundle b=new android.os.Bundle();
            b.putString("timing","MIXED158 first="+first+" total="+total+" worker="+p.metrics.first+" engine="+p.metrics.engine);
            lab.i.sendStatus(2,b);
            j.test.runOnMainSync(()->{p.query.setText("nexvary");p.run();p.query.setText("never-present-158");});
            j.waitFor("latest query",()->p.metrics!=null&&p.metrics.cached&&p.metrics.count==0);
            assertFalse(p.out.getText().toString().contains("NEXVARY"));
        }finally{j.close(p);}
    }
}
