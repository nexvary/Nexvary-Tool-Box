package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;

/** Disposable emulator only. Feed real content URIs at the picker result boundary. */
public class JourneyTest {
    final Instrumentation test=InstrumentationRegistry.getInstrumentation();
    final Context c=test.getTargetContext();
    final List<Uri> created=new ArrayList<>();
    String initial;
    @Before public void setup(){
        assertTrue(c.getPackageName().endsWith(".internal"));assertFalse(PasscodeStore.configured(c));
        initial=c.getSharedPreferences("file_hub",0).getString("ui_language","");
    }
    @After public void cleanup(){
        for(Uri u:created)c.getContentResolver().delete(u,null,null);
        language(initial);
    }
    void language(String s){c.getSharedPreferences("file_hub",0).edit().putString("ui_language",s).commit();}
    Uri sample(String name,String mime,String asset)throws Exception{
        ContentValues v=new ContentValues();v.put("_display_name",name);v.put("mime_type",mime);
        Uri u=c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
        assertNotNull(u);created.add(u);
        try(OutputStream out=c.getContentResolver().openOutputStream(u)){
            if(asset==null)BitmapFactory.decodeResource(c.getResources(),R.drawable.ic_images_emerald).compress(Bitmap.CompressFormat.PNG,100,out);
            else try(InputStream in=test.getContext().getAssets().open(asset)){
                byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            }
        }
        return u;
    }
    <A extends Activity>A open(Class<A> type,Uri u){
        SessionGuard.unlocked=true;
        return type.cast(test.startActivitySync(new Intent(c,type).setData(u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
    }
    static void path(Instrumentation test,String id){
        Bundle event=new Bundle();event.putString("card_path159",id);test.sendStatus(2,event);
    }
    /** Enter via the actual dashboard. Intercept only the external document picker. */
    <A extends Activity>A fromCard(Class<A> type,String id,Uri input){
        AllInOneHubActivity home=open(AllInOneHubActivity.class,null);
        ToolRegistry.Tool tool=ToolRegistry.find(id);assertNotNull(id,tool);
        Instrumentation.ActivityMonitor picker=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                if(!Intent.ACTION_OPEN_DOCUMENT.equals(intent.getAction()))return null;
                return input==null?new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null):
                    new Instrumentation.ActivityResult(Activity.RESULT_OK,new Intent().setData(input));
            }
        };
        test.addMonitor(picker);
        try{
            waitFor(id+" dashboard",home::hasWindowFocus);
            A page=follow(type,()->{
                home.select(tool.tab);
                View card=home.findViewById(R.id.toolResults).findViewWithTag(id);
                assertNotNull(id,card);assertTrue(id,card.performClick());
            });
            if(input!=null)assertEquals(id,input,page.getIntent().getData());
            waitFor(id+" destination",page::hasWindowFocus);
            path(test,id);
            return page;
        }finally{test.removeMonitor(picker);test.runOnMainSync(home::finish);}
    }
    long waitBudget(){
        android.os.Bundle args=androidx.test.platform.app.InstrumentationRegistry.getArguments();
        return ("yes".equals(args.getString("upgrade"))||"8h".equals(args.getString("soak159")))?300000L:30000L;
    }
    void waitFor(String name,BooleanSupplier b){
        for(int i=0;i<waitBudget()/200;i++){
            boolean[] ok={false};test.runOnMainSync(()->ok[0]=b.getAsBoolean());
            if(ok[0])return;SystemClock.sleep(200);
        }
        fail(name);
    }
    <A extends Activity>A follow(Class<A> type,Runnable trigger){
        Instrumentation.ActivityMonitor m=test.addMonitor(type.getName(),null,false);
        try{test.runOnMainSync(trigger);A a=type.cast(test.waitForMonitorWithTimeout(m,waitBudget()));assertNotNull(type.getName(),a);test.waitForIdleSync();return a;}
        finally{test.removeMonitor(m);}
    }
    void close(Activity a){
        test.runOnMainSync(a::onBackPressed);test.waitForIdleSync();
        if(a.isFinishing())waitFor("activity destroyed before reuse: "+a.getLocalClassName(),a::isDestroyed);
    }
    @Test public void filePdfBack()throws Exception{
        Uri pdf=sample("example.pdf","application/pdf","1.pdf");
        for(String lang:new String[]{"ar","en"}){
            language(lang);
            UniversalFileHubActivity hub=open(UniversalFileHubActivity.class,null);
            test.runOnMainSync(()->hub.onActivityResult(7001,Activity.RESULT_CANCELED,null));
            assertNull(hub.current);
            SafeOpenActivity check=follow(SafeOpenActivity.class,()->hub.onActivityResult(7001,Activity.RESULT_OK,new Intent().setData(pdf)));
            waitFor("analysis",()->check.findViewById(R.id.safeOpenContinue).isEnabled());
            PdfReaderActivity reader=follow(PdfReaderActivity.class,()->check.findViewById(R.id.safeOpenContinue).performClick());
            assertNotNull(reader.page.getDrawable());assertEquals(pdf,reader.getIntent().getData());
            close(reader);close(check);assertEquals(pdf,hub.current);close(hub);
        }
    }
    @Test public void imageCopy()throws Exception{
        Uri photo=sample("picture.png","image/png",null);
        for(String lang:new String[]{"ar","en"}){
            language(lang);ImagePreviewActivity view=open(ImagePreviewActivity.class,photo);
            waitFor("preview",()->view.findViewById(R.id.editCopy).isEnabled());
            ImageToolsActivity edit=follow(ImageToolsActivity.class,()->view.findViewById(R.id.editCopy).performClick());
            assertEquals(photo,edit.uri);
            test.runOnMainSync(()->{edit.findViewById(R.id.rotateImage).performClick();edit.findViewById(R.id.savePng).performClick();});
            assertFalse(edit.dirty);assertTrue(edit.status.getText().toString().contains(".png"));
            close(edit);assertFalse(view.isFinishing());close(view);
        }
    }
    @Test public void mergeAndVault()throws Exception{
        Uri x=sample("أول.pdf","application/pdf","1.pdf"),y=sample("ثاني.pdf","application/pdf","2.pdf");
        ClipData clip=ClipData.newRawUri("PDF",x);clip.addItem(new ClipData.Item(y));
        Intent pair=new Intent();pair.setClipData(clip);
        for(String lang:new String[]{"ar","en"}){
            language(lang);
            PdfToolsActivity pdf=open(PdfToolsActivity.class,x);
            test.runOnMainSync(()->pdf.onActivityResult(8201,Activity.RESULT_OK,pair));
            waitFor("merged",()->pdf.status.getText().toString().contains("merged_"));close(pdf);
            FileVaultActivity vault=open(FileVaultActivity.class,null);
            Set<File> before=new HashSet<>(Arrays.asList(vault.dir().listFiles()));
            test.runOnMainSync(()->vault.onActivityResult(8301,Activity.RESULT_OK,pair));
            waitFor("vault",()->vault.dir().listFiles((d,s)->s.endsWith(".nvy")&&!before.contains(new File(d,s))).length==2);
            HashSet<String> names=new HashSet<>();
            for(File f:vault.dir().listFiles())if(!before.contains(f)&&f.getName().endsWith(".nvy")){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();names.add(VaultCrypto.store().load(f,bytes)[0]);assertTrue(bytes.size()>100);
            }
            assertEquals(2,names.size());assertTrue(names.stream().anyMatch(s->s.contains("أول")));close(vault);
        }
    }
    @Test public void media()throws Exception{
        Uri video=sample("sample.mp4","video/mp4","lab.mp4");
        for(String lang:new String[]{"en","ar"}){
            language(lang);
            File srt=new File(c.getCacheDir(),"lab.srt");
            try(PrintWriter out=new PrintWriter(srt)){out.println("1\n00:00:00,000 --> 00:00:01,900\nمرحبا");}
            SubtitleVideoActivity player=open(SubtitleVideoActivity.class,video);
            test.runOnMainSync(()->player.onActivityResult(8101,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(srt))));
            waitFor("subtitle loaded asynchronously",()->!player.cues.isEmpty());
            assertEquals(1,player.cues.size());assertEquals("مرحبا",player.cues.get(0).text);close(player);
            AudioExtractActivity a=open(AudioExtractActivity.class,null);
            test.runOnMainSync(()->a.onActivityResult(9701,Activity.RESULT_OK,new Intent().setData(video)));
            waitFor("AAC",()->a.out.getText().toString().contains(".m4a"));close(a);
        }
    }
    @Test public void missingFileAndFirstScan()throws Exception{
        for(String lang:new String[]{"ar","en"}){
            language(lang);VirusScanActivity scan=open(VirusScanActivity.class,null);
            assertTrue(((LinearLayout)scan.findViewById(R.id.virusResults)).getChildCount()==0);
            test.runOnMainSync(()->scan.onActivityResult(96,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(new File(c.getApplicationInfo().sourceDir)))));
            waitFor("apk",()->((LinearLayout)scan.findViewById(R.id.virusResults)).getChildCount()==1);close(scan);
            SafeOpenActivity check=open(SafeOpenActivity.class,Uri.parse("content://example.invalid/missing"));
            waitFor("missing",()->check.out.getText().toString().equals(check.getString(R.string.open_failed)));
            assertFalse(check.findViewById(R.id.safeOpenContinue).isEnabled());close(check);
        }
    }
}
