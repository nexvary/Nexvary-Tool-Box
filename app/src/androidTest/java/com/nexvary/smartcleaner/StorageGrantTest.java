package com.nexvary.smartcleaner;

import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class StorageGrantTest {
    final android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();
    final Context ctx=i.getTargetContext();
    final String pkg="com.nexvary.smartcleaner.internal";
    final Uri tree=DocumentsContract.buildTreeDocumentUri(pkg+".test.fixture","root");
    void change(String action)throws Exception{
        try(BufferedReader r=new BufferedReader(new InputStreamReader(new ParcelFileDescriptor.AutoCloseInputStream(
            i.getUiAutomation().executeShellCommand("am broadcast --user 0 -a "+action+" -n "+pkg+".test/com.nexvary.smartcleaner.TestGrant157"))))){
            assertTrue(r.lines().anyMatch(s->s.contains("result=157")));
        }
    }
    @Test public void revokedTree()throws Exception{
        assertEquals(pkg,ctx.getPackageName());
        ContentResolver cr=ctx.getContentResolver();
        String name="ملف-"+UUID.randomUUID()+".bin";
        Uri file=DocumentsContract.buildDocumentUriUsingTree(tree,name);
        File original=File.createTempFile("lab-",".nvy",ctx.getCacheDir());
        assertTrue(original.delete());
        byte[] bytes={1,2,3,4,5};
        VaultCrypto.store().save(new ByteArrayInputStream(bytes),original,name,"application/octet-stream");
        try{
            change("grant");
            cr.takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            VaultExport.publish(ctx,original,tree,name);
            VaultExport.publish(ctx,original,tree,name);
            try(InputStream in=cr.openInputStream(file)){
                ByteArrayOutputStream out=new ByteArrayOutputStream();ArchiveIO.copy(in,out,5);assertArrayEquals(bytes,out.toByteArray());
            }
            change("revoke");
            assertFalse(cr.getPersistedUriPermissions().stream().anyMatch(p->tree.equals(p.getUri())));
            try(InputStream in=cr.openInputStream(file)){fail("Unexpected access");}catch(SecurityException expected){}
            try{VaultExport.publish(ctx,original,tree,name);fail("Export without grant");}catch(SecurityException|IOException expected){}
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            VaultCrypto.reader().load(original,out);assertArrayEquals(bytes,out.toByteArray());
            change("grant");
            try(InputStream in=cr.openInputStream(file)){
                ByteArrayOutputStream restored=new ByteArrayOutputStream();ArchiveIO.copy(in,restored,5);
                assertArrayEquals(bytes,restored.toByteArray());
            }
        }finally{original.delete();change("revoke");}
    }
}
