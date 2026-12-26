package com.nexvary.smartcleaner;

import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.os.*;
import android.database.Cursor;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class StorageFault159Test {
    final StorageGrantTest g=new StorageGrantTest();
    final Context c=g.ctx;
    final ContentResolver cr=c.getContentResolver();
    final byte[] payload=new byte[262147];
    @Before public void isolated(){
        assertTrue(c.getPackageName().endsWith(".internal"));
        assertFalse(PasscodeStore.configured(c));
        new Random(159).nextBytes(payload);
    }
    Set<String> names()throws Exception{
        Set<String> ids=new HashSet<>();
        try(Cursor cursor=cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(g.tree,"root"),
                new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
            assertNotNull(cursor);while(cursor.moveToNext())ids.add(cursor.getString(0));
        }
        return ids;
    }
    byte[] read(Uri u)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=cr.openInputStream(u)){ArchiveIO.copy(in,bytes,payload.length);}
        return bytes.toByteArray();
    }
    @Test public void publishRetry()throws Exception{
        String name=UUID.randomUUID()+".bin";
        File src=new File(c.getCacheDir(),name+".nvy");
        VaultCrypto.writer(c).save(new ByteArrayInputStream(payload),src,name,"application/octet-stream");
        byte[] original=Files.readAllBytes(src.toPath());
        g.change("grant");
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(g.tree,"root");
        Uri old=DocumentsContract.createDocument(cr,parent,"application/octet-stream",name);
        byte[] sentinel={2,5,7};
        try(OutputStream out=cr.openOutputStream(old)){out.write(sentinel);}
        try{
            Set<String> before=names();
            for(String fault:new String[]{"full","short","rename"}){
                g.change("fixture159."+fault);
                try{
                    VaultExport.publish(c,src,g.tree,name);
                    fail("Published after "+fault);
                }catch(IOException expected){
                    if(fault.equals("full"))g.change("fixture159.observed");
                }finally{g.change("fixture159.normal");}
                assertEquals(fault,before,names());assertArrayEquals(sentinel,read(old));
                assertArrayEquals(original,Files.readAllBytes(src.toPath()));
                VaultExport.publish(c,src,g.tree,name);
                Set<String> fresh=names();fresh.removeAll(before);assertEquals(1,fresh.size());
                String id=fresh.iterator().next();assertTrue(id.endsWith("-"+name));
                Uri restored=DocumentsContract.buildDocumentUriUsingTree(g.tree,id);
                assertArrayEquals(payload,read(restored));assertArrayEquals(sentinel,read(old));
                assertTrue(DocumentsContract.deleteDocument(cr,restored));
                Bundle b=new Bundle();b.putString("retry159",fault+" verified");g.i.sendStatus(2,b);
            }
        }finally{
            g.change("fixture159.normal");DocumentsContract.deleteDocument(cr,old);
            g.change("revoke");src.delete();
        }
    }
    File record(String id){return new File(c.getFilesDir(),"vault/"+id+".nvy");}
    @Test public void stageInterruption()throws Exception{
        Assume.assumeTrue("yes".equals(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("interrupt159")));
        File prior=record("fixture-prior159");prior.getParentFile().mkdirs();
        assertFalse(prior.exists());assertFalse(record("fixture-next159").exists());
        VaultCrypto.writer(c).save(new ByteArrayInputStream(payload),prior,"prior","application/octet-stream");
        try(InputStream stream=new ByteArrayInputStream(payload){
            @Override public synchronized int read(byte[] b,int off,int len){
                if(pos>=131072){
                    Bundle event=new Bundle();event.putString("phase159","interruption_ready");g.i.sendStatus(2,event);
                    SystemClock.sleep(90000);
                    throw new AssertionError("CI did not interrupt the writer");
                }
                return super.read(b,off,len);
            }
        }){VaultCrypto.writer(c).save(stream,record("fixture-next159"),"pending","application/octet-stream");}
    }
    @Test public void afterInterruption()throws Exception{
        Assume.assumeTrue("restart159".equals(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("labGroup")));
        File prior=record("fixture-prior159"),next=record("fixture-next159");
        assertTrue(prior.isFile());assertFalse(next.exists());
        new JourneyTest().waitFor("staging cleanup",()->{
            File[] pending=prior.getParentFile().listFiles((d,n)->n.startsWith("vault-")&&n.endsWith(".part"));
            return pending!=null&&pending.length==0;
        });
        VaultCrypto.writer(c).save(new ByteArrayInputStream(payload),next,"retry","application/octet-stream");
        for(File f:new File[]{prior,next}){
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            assertEquals(f==prior?"prior":"retry",VaultCrypto.reader().load(f,data)[0]);
            assertArrayEquals(payload,data.toByteArray());
        }
        assertTrue(prior.delete());assertTrue(next.delete());
    }
}
