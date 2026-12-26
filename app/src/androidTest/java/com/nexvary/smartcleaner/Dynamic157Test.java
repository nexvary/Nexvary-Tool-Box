package com.nexvary.smartcleaner;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.provider.*;
import java.io.*;
import java.util.*;
import java.lang.reflect.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Disposable synthetic profiles only. Intercept external destinations without launching them. */
public class Dynamic157Test {
    final JourneyTest lab=new JourneyTest();
    final Instrumentation i=lab.test;
    final Context c=lab.c;
    final Inventory157Test.Capture capture=new Inventory157Test.Capture();
    @Before public void isolated(){lab.setup();}
    @After public void cleanup(){i.removeMonitor(capture);lab.cleanup();}
    void inject(Activity a,String name,Class<?>[] types,Object... args){
        try{
            Method m=a.getClass().getDeclaredMethod(name,types);
            m.setAccessible(true);m.invoke(a,args);
        }catch(Exception e){throw new AssertionError(e);}
    }
    void touch(Activity a,int container){
        LinearLayout box=a.findViewById(container);
        capture.last=null;
        assertTrue(box.getChildAt(box.getChildCount()-1).performClick());
        assertNotNull(capture.last);
    }
    @Test public void generatedCards(){
        String pkg=c.getPackageName();
        MainActivity main=lab.open(MainActivity.class,null);
        i.addMonitor(capture);
        try{
            i.runOnMainSync(()->{
                MediaItem item=new MediaItem(Uri.parse("content://example/157"),"file.png",10,0,"image/png","");
                inject(main,"addCategory",new Class[]{String.class,int.class,int.class,List.class},"fixture",R.string.app_name,R.string.app_name,Collections.singletonList(item));
                touch(main,R.id.categoryContainer);
                assertEquals(DetailsActivity.class.getName(),capture.last.getComponent().getClassName());
                assertEquals("fixture",capture.last.getStringExtra("type"));
            });
        }finally{i.removeMonitor(capture);lab.close(main);}
        for(Class<? extends Activity> type:Arrays.asList(SecurityCenterActivity.class,ScamShieldActivity.class)){
            Activity a=lab.open(type,null);i.addMonitor(capture);
            try{
                i.runOnMainSync(()->{
                    if(a instanceof SecurityCenterActivity){
                        InstalledAppRiskResult r=new InstalledAppRiskResult();r.packageName=pkg;r.appName="Fixture";
                        inject(a,"addResult",new Class[]{InstalledAppRiskResult.class},r);
                        touch(a,R.id.securityResults);
                    }else{
                        inject(a,"addAppRow",new Class[]{String.class,String.class,int.class,List.class},"Fixture",pkg,5,Collections.singletonList("test"));
                        touch(a,R.id.riskyApps);
                    }
                    assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,capture.last.getAction());
                    assertEquals("package:"+pkg,capture.last.getDataString());
                });
            }finally{i.removeMonitor(capture);lab.close(a);}
        }
    }
    @Test public void navigationRows()throws Exception{
        AllInOneHubActivity home=lab.open(AllInOneHubActivity.class,null);i.addMonitor(capture);
        try{
            Field field=home.getClass().getDeclaredField("list");field.setAccessible(true);
            LinearLayout list=(LinearLayout)field.get(home);
            i.runOnMainSync(()->{
                home.select(0);
                assertTrue(list.getChildAt(list.getChildCount()-1).performClick());
                assertEquals(UniversalFileHubActivity.class.getName(),capture.last.getComponent().getClassName());
                home.findViewById(R.id.options).performClick();
                ViewGroup box=(ViewGroup)home.options.findViewById(R.id.hubExit).getParent();
                assertTrue(box.getChildAt(2).performClick());
                assertEquals(AboutActivity.class.getName(),capture.last.getComponent().getClassName());
                assertFalse(home.options.isShowing());
            });
        }finally{i.removeMonitor(capture);lab.close(home);}
        UniversalFileHubActivity hub=lab.open(UniversalFileHubActivity.class,null);i.addMonitor(capture);
        try{
            i.runOnMainSync(()->{
                Uri u=Uri.parse("content://example/157");
                for(LinearLayout box:new LinearLayout[]{hub.recent,hub.fav}){
                    hub.row(box,u+"|ملف.pdf");box.setVisibility(View.VISIBLE);
                    assertTrue(box.getChildAt(box.getChildCount()-1).performClick());
                    assertEquals(u,capture.last.getData());
                    assertEquals(SafeOpenActivity.class.getName(),capture.last.getComponent().getClassName());
                }
            });
        }finally{i.removeMonitor(capture);lab.close(hub);}
    }
    @Test public void paneSelection()throws Exception{
        StorageGrantTest provider=new StorageGrantTest();
        provider.change("grant");
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(provider.tree,"root");
        String name="row-"+UUID.randomUUID()+".txt";
        Uri f=DocumentsContract.createDocument(c.getContentResolver(),parent,"text/plain",name);
        assertNotNull(f);
        DualPaneFileManagerActivity a=lab.open(DualPaneFileManagerActivity.class,null);
        try{
            i.runOnMainSync(()->{
                a.leftTree=provider.tree;a.rightTree=provider.tree;a.render();
            });
            lab.waitFor("both folder cursors",()->a.leftList.getChildCount()>0&&a.rightList.getChildCount()>0);
            i.runOnMainSync(()->{
                for(LinearLayout box:new LinearLayout[]{a.leftList,a.rightList}){
                    for(int j=0;j<box.getChildCount();j++){
                        TextView t=(TextView)box.getChildAt(j);
                        if(t.getText().toString().contains(name))assertTrue(t.performClick());
                    }
                }
                assertEquals(f,a.leftSelected);assertEquals(f,a.rightSelected);
            });
        }finally{lab.close(a);DocumentsContract.deleteDocument(c.getContentResolver(),f);provider.change("revoke");}
    }
    @Test public void vaultRows()throws Exception{
        for(boolean media:new boolean[]{false,true}){
            File root=new File(c.getFilesDir(),media?"media_vault":"vault");root.mkdirs();
            File f=new File(root,UUID.randomUUID()+".nvy");
            String name="ملف-"+UUID.randomUUID()+".png";
            try(InputStream in=i.getContext().getAssets().open("test.png")){VaultCrypto.store().save(in,f,name,"image/png");}
            byte[] digest=java.nio.file.Files.readAllBytes(f.toPath());
            Activity a=media?lab.open(MediaVaultActivity.class,null):lab.open(FileVaultActivity.class,null);
            try{
                LinearLayout box=media?((MediaVaultActivity)a).list:((FileVaultActivity)a).list;
                lab.waitFor("vault foreground",a::hasWindowFocus);
                lab.waitFor("vault child",()->{
                    for(int j=0;j<box.getChildCount();j++){
                        TextView row=(TextView)box.getChildAt(j);
                        if(row.getText().toString().contains(name))return row.performClick();
                    }
                    return false;
                });
                lab.waitFor("modal",()->!a.hasWindowFocus());
                UiAutomation ui=i.getUiAutomation();
                android.accessibilityservice.AccessibilityServiceInfo info=ui.getServiceInfo();
                info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
                ui.setServiceInfo(info);
                boolean cancelled=false;
                for(int attempt=0;attempt<100&&!cancelled;attempt++){
                    SystemClock.sleep(150);
                    android.view.accessibility.AccessibilityNodeInfo dialog=ui.getRootInActiveWindow();
                    if(dialog==null||!c.getPackageName().contentEquals(dialog.getPackageName()))continue;
                    for(android.view.accessibility.AccessibilityNodeInfo button:dialog.findAccessibilityNodeInfosByViewId("android:id/button2")){
                        if(button.isVisibleToUser()&&button.isEnabled()){
                            cancelled=button.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);
                            break;
                        }
                    }
                }
                assertTrue("Explicit vault dialog cancel",cancelled);
                lab.waitFor("cancel",()->!a.isFinishing()&&!a.isDestroyed()&&a.hasWindowFocus());
                assertArrayEquals(digest,java.nio.file.Files.readAllBytes(f.toPath()));
            }finally{i.runOnMainSync(()->{if(!a.isDestroyed())a.finish();});f.delete();}
        }
    }
}
