package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Journeys158Test {
    final JourneyTest lab=new JourneyTest();
    final Instrumentation i=lab.test;
    AllInOneHubActivity home;

    @Before public void prepare(){
        lab.setup();
        home=lab.open(AllInOneHubActivity.class,null);
    }
    @After public void done(){
        if(home!=null)i.runOnMainSync(home::finish);
        lab.cleanup();
    }
    <T extends Activity>T card(Class<T> type,String id){
        T page=lab.follow(type,()->{
            ToolRegistry.Tool t=ToolRegistry.find(id);
            assertNotNull(id,t);
            home.select(t.tab);
            View card=home.findViewById(R.id.toolResults).findViewWithTag(id);
            assertNotNull(id,card);assertTrue(card.performClick());
        });
        JourneyTest.path(i,id);return page;
    }
    @Test public void linkAndPayload(){
        LinkScannerActivity a=card(LinkScannerActivity.class,"link_scanner");
        i.runOnMainSync(()->{
            EditText in=a.findViewById(R.id.linkInput);
            TextView out=a.findViewById(R.id.linkResult);
            in.setText("  ");a.findViewById(R.id.checkLinkButton).performClick();
            assertEquals(a.getString(R.string.enter_link),out.getText().toString());
            in.setText("https://example.org");a.findViewById(R.id.checkLinkButton).performClick();
            assertTrue(out.getText().toString().contains(a.getString(R.string.link_unknown)));
        });
        lab.close(a);
        QrPayloadAnalyzerActivity q=card(QrPayloadAnalyzerActivity.class,"qr_payload_analyzer");
        i.runOnMainSync(()->{
            q.input.setText("");q.findViewById(R.id.analyzeQrPayload).performClick();
            assertEquals(q.getString(R.string.enter_qr_payload),q.out.getText().toString());
            q.input.setText("https://example.org/اختبار");q.findViewById(R.id.analyzeQrPayload).performClick();
            assertTrue(q.out.getText().toString().contains("example.org"));
        });
        lab.close(q);
    }
    @Test public void passwordOptions(){
        PasswordGeneratorActivity p=card(PasswordGeneratorActivity.class,"password_generator");
        i.runOnMainSync(()->{
            assertTrue((p.getWindow().getAttributes().flags&android.view.WindowManager.LayoutParams.FLAG_SECURE)!=0);
            for(boolean symbol:new boolean[]{false,true,false})for(int n:new int[]{0,5,p.len.getMax()}){
                p.len.setProgress(n);
                p.symbols.setChecked(symbol);
                assertTrue(p.findViewById(R.id.generatePassword).performClick());
                String value=p.out.getText().toString();
                assertEquals(Math.min(12+n,64),value.length());
                assertTrue(value.matches(".*[A-Z].*")&&value.matches(".*[a-z].*")&&value.matches(".*[0-9].*"));
                assertTrue(symbol==value.matches(".*[^a-zA-Z0-9].*"));
            }
        });
        lab.close(p);
    }
    @Test public void qrPublishedAndDecoded()throws Exception{
        QrGeneratorActivity q=card(QrGeneratorActivity.class,"qr_generator");
        File folder=new File(q.getExternalFilesDir(null),"QR");
        Set<String> before=new HashSet<>();
        if(folder.isDirectory())Collections.addAll(before,folder.list());
        String text="NEXVARY • اختبار / 158 ?&";
        i.runOnMainSync(()->{
            q.input.setText("");q.findViewById(R.id.generateQr).performClick();
            assertNull(q.bitmap);
            q.input.setText(text);q.findViewById(R.id.generateQr).performClick();
        });
        lab.waitFor("generated",()->q.bitmap!=null);
        i.runOnMainSync(()->q.findViewById(R.id.saveQr).performClick());
        lab.waitFor("published",()->q.out.getText().toString().contains(".png"));
        int created=0;
        for(File f:folder.listFiles()){
            if(before.contains(f.getName())||!f.getName().endsWith(".png"))continue;
            created++;
            Bitmap b=BitmapFactory.decodeFile(f.getPath());
            assertEquals(900,b.getWidth());assertEquals(900,b.getHeight());
            int[] pixels=new int[900*900];b.getPixels(pixels,0,900,0,0,900,900);b.recycle();
            BinaryBitmap image=new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(900,900,pixels)));
            assertEquals(text,new com.google.zxing.qrcode.QRCodeReader().decode(image).getText());
            assertTrue(f.delete());
        }
        assertEquals(1,created);
        i.runOnMainSync(()->{q.input.setText("changed");assertNull(q.bitmap);});
        lab.close(q);
    }
    @Test public void pdfFromCard()throws Exception{
        Uri file=lab.sample("lab158.pdf","application/pdf","pages10.pdf");
        String before=FileTypeUtils.sha256(lab.c,file);
        PdfTextSearchActivity p=card(PdfTextSearchActivity.class,"pdf_text_search");
        i.runOnMainSync(()->{
            p.onActivityResult(p.PICK,0,null);
            p.findViewById(R.id.runPdfSearch).performClick();
            assertEquals(p.getString(R.string.required_pdf158),p.out.getText().toString());
            p.onActivityResult(p.PICK,Activity.RESULT_OK,new Intent().setData(file));
            p.query.setText("sunrise");p.findViewById(R.id.runPdfSearch).performClick();
        });
        lab.waitFor("two expected pages",()->p.metrics!=null&&p.metrics.count==2);
        i.runOnMainSync(()->{
            String s=p.out.getText().toString();
            assertTrue(s.contains(p.getString(R.string.page158,1))&&s.contains(p.getString(R.string.page158,8)));
            p.query.setText("absent158");p.findViewById(R.id.runPdfSearch).performClick();
        });
        lab.waitFor("no hits",()->p.metrics!=null&&p.metrics.count==0&&p.getString(R.string.matches_found,0).contentEquals(p.out.getText()));
        assertEquals(before,FileTypeUtils.sha256(lab.c,file));
        lab.close(p);
    }
}
