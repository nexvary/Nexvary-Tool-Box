package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.*;
import static org.junit.Assert.*;

/** Disposable emulators only. Test real activity results while replacing external picker windows. */
public class Flow159Test {
    final Journeys158Test flow=new Journeys158Test();
    final JourneyTest lab=flow.lab;
    final Instrumentation i=lab.test;
    final Context c=lab.c;
    @Before public void setup(){flow.prepare();}
    @After public void finish(){flow.done();}
    void click(Activity page,int id){
        i.runOnMainSync(()->assertTrue(page.findViewById(id).performClick()));
    }
    private void chooseOther(Activity page){
        for(int n=0;n<100;n++){
            SystemClock.sleep(150);
            AccessibilityNodeInfo root=i.getUiAutomation().getRootInActiveWindow();
            if(root==null||!c.getPackageName().contentEquals(root.getPackageName()))continue;
            for(AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(page.getString(R.string.choose_other_folder))){
                while(node!=null&&!node.isClickable())node=node.getParent();
                if(node!=null&&node.performAction(AccessibilityNodeInfo.ACTION_CLICK))return;
            }
        }
        fail("volume selection");
    }
    void select(Activity page,int id,Uri uri,String action){
        AtomicInteger requests=new AtomicInteger();
        Instrumentation.ActivityMonitor m=new Instrumentation.ActivityMonitor(){
            @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                assertEquals(action,intent.getAction());requests.incrementAndGet();
                return new Instrumentation.ActivityResult(uri==null?0:-1,uri==null?null:new Intent().setData(uri));
            }
        };
        i.addMonitor(m);
        try{
            click(page,id);i.waitForIdleSync();
            if(requests.get()==0&&(id==R.id.pickFolderOrganizer||id==R.id.pickFolderDuplicates||id==R.id.folderScanButton)){
                chooseOther(page);
                lab.waitFor("tree intent",()->requests.get()==1);
                i.waitForIdleSync();
            }
            assertEquals(1,requests.get());
        }
        finally{i.removeMonitor(m);}
    }
    void select(Activity page,int id,Uri u){select(page,id,u,Intent.ACTION_OPEN_DOCUMENT);}
    @Test public void retryBudget()throws Exception{
        assertTrue(c.getPackageName().endsWith(".internal"));
        Context isolated=new ContextWrapper(c){
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return super.getSharedPreferences("test159_"+name,mode);
            }
        };
        SharedPreferences state=isolated.getSharedPreferences("lock_attempts159",0);
        SharedPreferences secrets=isolated.getSharedPreferences("nexvary_lock",0);
        try{
            state.edit().clear().commit();
            String code=PasscodeStore.setup(isolated,"146801");
            for(int n=0;n<4;n++)assertEquals(-1,PasscodeStore.checkAttempt(isolated,"0000",false));
            assertEquals(30,PasscodeStore.checkAttempt(isolated,"0000",false));
            assertTrue(PasscodeStore.checkAttempt(isolated,"146801",false)>0);
            assertEquals(0,PasscodeStore.checkAttempt(isolated,code,true));
            assertEquals(0,PasscodeStore.checkAttempt(isolated,"146801",false));
            assertTrue(state.getAll().isEmpty());
        }finally{
            state.edit().clear().commit();
            secrets.edit().clear().commit();
        }
    }
    @Test public void compare()throws Exception{
        ChecksumCompareActivity a=flow.card(ChecksumCompareActivity.class,"checksum_compare");
        Uri first=lab.sample("one.pdf","application/pdf","1.pdf");
        Uri second=lab.sample("two.pdf","application/pdf","1.pdf");
        Uri different=lab.sample("third.pdf","application/pdf","2.pdf");
        try{
            select(a,R.id.pickFileA,null);assertNull(a.a);
            select(a,R.id.pickFileA,first);select(a,R.id.pickFileB,null);assertNull(a.b);
            select(a,R.id.pickFileB,second);
            String expected=FileTypeUtils.sha256(c,first);
            lab.waitFor("equal files",()->a.out.getText().toString().equals(a.getString(R.string.files_identical)+"\n\nA:\n"+expected+"\n\nB:\n"+expected));
            select(a,R.id.pickFileB,Uri.fromFile(new File(c.getCacheDir(),"absent159")));
            lab.waitFor("read failure",()->a.getString(R.string.open_failed).contentEquals(a.out.getText()));
            select(a,R.id.pickFileB,different);
            String other=FileTypeUtils.sha256(c,different);assertNotEquals(expected,other);
            lab.waitFor("different files",()->a.out.getText().toString().equals(a.getString(R.string.files_different)+"\n\nA:\n"+expected+"\n\nB:\n"+other));
            assertEquals(expected,FileTypeUtils.sha256(c,first));
        }finally{lab.close(a);}
    }
    @Test public void session(){
        SafeSessionActivity a=flow.card(SafeSessionActivity.class,"safe_session");
        try{
            for(int repeat=0;repeat<2;repeat++){
                click(a,R.id.startSafeSession);
                assertTrue(c.getSharedPreferences("safe_session",0).getBoolean("on",false));
                assertEquals(a.getString(R.string.safe_session_on),a.state.getText().toString());
                click(a,R.id.endSafeSession);
                assertFalse(c.getSharedPreferences("safe_session",0).getBoolean("on",true));
                assertEquals(a.getString(R.string.safe_session_off),a.state.getText().toString());
            }
            Activity next=lab.follow(BankingSafetyActivity.class,()->assertTrue(a.findViewById(R.id.safeSessionChecklist).performClick()));
            lab.close(next);lab.waitFor("return to session",a::hasWindowFocus);
            assertFalse(SafeSessionStore.on(c));
        }finally{lab.close(a);}
    }
    @Test public void messages(){
        ScamMessageActivity a=flow.card(ScamMessageActivity.class,"scam_message");
        try{
            click(a,R.id.clearScamHistory);
            i.runOnMainSync(()->a.input.setText("   "));
            click(a,R.id.analyzeMessageButton);
            assertEquals(a.getString(R.string.enter_message),a.result.getText().toString());
            assertTrue(ScamHistoryStore.get(c).isEmpty());
            for(String text:new String[]{"urgent bank OTP","عاجل بنك رمز التحقق"}){
                i.runOnMainSync(()->a.input.setText(text));
                click(a,R.id.analyzeMessageButton);
                assertTrue(a.result.getText().toString().contains(a.getString(R.string.high_risk)));
                String h=ScamHistoryStore.get(c);
                assertTrue(h.contains("90/100"));assertFalse(h.contains(text));
                click(a,R.id.clearScamHistory);
                assertTrue(ScamHistoryStore.get(c).isEmpty());
                assertEquals(a.getString(R.string.no_scam_history),a.history.getText().toString());
            }
        }finally{lab.close(a);}
    }
    @Test public void sensitiveClipboard(){
        PasswordGeneratorActivity p=flow.card(PasswordGeneratorActivity.class,"password_generator");
        ClipboardManager clipboard=c.getSystemService(ClipboardManager.class);
        try{
            lab.waitFor("clipboard owner",p::hasWindowFocus);
            click(p,R.id.copyPassword);
            i.runOnMainSync(()->{
                ClipData data=clipboard.getPrimaryClip();
                assertNotNull(data);
                assertTrue(data.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE"));
                assertTrue(p.out.getText().toString().contentEquals(data.getItemAt(0).getText()));
                assertNull(ClipboardInput.read(p));
            });
        }finally{lab.close(p);}
        SmartClipboardActivity h=flow.card(SmartClipboardActivity.class,"smart_clipboard");
        try{
            lab.waitFor("capture owner",h::hasWindowFocus);
            click(h,R.id.clearClipboardHistory);click(h,R.id.captureClipboard);
            assertTrue(ClipboardHistoryStore.get(c).isEmpty());
            String text="https://example.org/159";
            i.runOnMainSync(()->clipboard.setPrimaryClip(ClipData.newPlainText("test",text)));
            for(int n=0;n<2;n++)click(h,R.id.captureClipboard);
            assertEquals(text,ClipboardHistoryStore.get(c));
            android.content.SharedPreferences history=c.getSharedPreferences("clipboard_history",0);
            assertFalse(history.contains("items"));
            assertTrue(history.contains("sealed"));
            assertFalse(history.getAll().toString().contains(text));
            history.edit().clear().putString("items",text).commit();
            assertEquals(text,ClipboardHistoryStore.get(c));
            assertFalse(history.contains("items"));
            assertEquals(1,h.list.getChildCount());
            click(h,R.id.clearClipboardHistory);assertTrue(ClipboardHistoryStore.get(c).isEmpty());
        }finally{lab.close(h);}
        LinkScannerActivity link=flow.card(LinkScannerActivity.class,"link_scanner");
        try{
            lab.waitFor("link focus",link::hasWindowFocus);
            click(link,R.id.pasteClipboardButton);
            assertEquals("https://example.org/159",((EditText)link.findViewById(R.id.linkInput)).getText().toString());
            i.runOnMainSync(clipboard::clearPrimaryClip);
            click(link,R.id.pasteClipboardButton);assertNotNull(((EditText)link.findViewById(R.id.linkInput)).getError());
        }finally{lab.close(link);}
    }
    void dialogPositive(){dialogButton("android:id/button1");}
    void dialogNegative(){dialogButton("android:id/button2");}
    private void dialogButton(String resource){
        UiAutomation ui=i.getUiAutomation();
        android.accessibilityservice.AccessibilityServiceInfo info=ui.getServiceInfo();
        info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        ui.setServiceInfo(info);
        for(int attempt=0;attempt<100;attempt++){
            SystemClock.sleep(150);
            AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root==null||!c.getPackageName().contentEquals(root.getPackageName()))continue;
            for(AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByViewId(resource)){
                if(node.isVisibleToUser()&&node.isEnabled()&&node.performAction(AccessibilityNodeInfo.ACTION_CLICK))return;
            }
        }
        fail("dialog "+resource);
    }
    @Test public void vaultRoundTrip()throws Exception{
        StorageGrantTest grant=new StorageGrantTest();
        grant.change("grant");
        String name="fixture-"+UUID.randomUUID()+".png";
        Uri source=lab.sample(name,"image/png","test.png");
        String sha=FileTypeUtils.sha256(c,source);
        Uri output=DocumentsContract.buildDocumentUriUsingTree(grant.tree,name);
        FileVaultActivity a=flow.card(FileVaultActivity.class,"file_vault");
        try{
            lab.waitFor("vault focus",a::hasWindowFocus);
            assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
            if("yes".equals(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("upgrade")))
                lab.waitFor("upgraded rows",()->a.list.getChildCount()>=100);
            int before=a.list.getChildCount();
            select(a,R.id.vaultImport,null);
            assertEquals(before,a.list.getChildCount());
            select(a,R.id.vaultImport,source);
            lab.waitFor("imported row",()->{
                for(int n=0;n<a.list.getChildCount();n++){
                    TextView row=(TextView)a.list.getChildAt(n);
                    if(row.getText().toString().contains(name))return row.performClick();
                }
                return false;
            });
            lab.waitFor("save dialog",()->!a.hasWindowFocus());
            Instrumentation.ActivityMonitor picker=new Instrumentation.ActivityMonitor(){
                @Override public Instrumentation.ActivityResult onStartActivity(Intent intent){
                    assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE,intent.getAction());
                    return new Instrumentation.ActivityResult(-1,new Intent().setData(grant.tree));
                }
            };
            i.addMonitor(picker);
            try{
                dialogPositive();
                lab.waitFor("published copy",()->a.getString(R.string.export_ok).contentEquals(a.status.getText()));
            }finally{i.removeMonitor(picker);}
            assertEquals(sha,FileTypeUtils.sha256(c,output));assertEquals(sha,FileTypeUtils.sha256(c,source));
            assertTrue(DocumentsContract.deleteDocument(c.getContentResolver(),output));
        }finally{lab.close(a);grant.change("revoke");}
    }
}
