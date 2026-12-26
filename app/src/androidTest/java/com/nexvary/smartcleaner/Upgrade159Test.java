package com.nexvary.smartcleaner;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;

/** Run seed once on a fresh, disposable earlier installation. Verify never recreates fixtures. */
public class Upgrade159Test {
    final Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
    final File root=new File(ctx.getFilesDir(),"vault");
    final String[] base={"بحث.pdf","صور.png","book.docx","نسخة.zip","empty","بحث.pdf"};
    final String[] names=java.util.Arrays.copyOf(base,100);
    {for(int i=base.length;i<names.length;i++) names[i]="عينة-"+i+".bin";}
    final String[] assets={"1.pdf","test.png","sample.docx",null,null,"2.pdf"};

    byte[] fixture(int i)throws Exception{
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();
        if(i>=base.length){
            byte[] data=new byte[128+i*11];
            new Random(1539L+i).nextBytes(data);
            return data;
        }
        if(i==3){
            try(ZipOutputStream z=new ZipOutputStream(buffer)){
                ZipEntry entry=new ZipEntry("folder/ملف.pdf");
                entry.setTime(1600000000000L);
                z.putNextEntry(entry);z.write(fixture(0));z.closeEntry();
            }
        }else if(assets[i]!=null){
            try(InputStream in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open(assets[i])){
                ArchiveIO.copy(in,buffer,10000000);
            }
        }
        return buffer.toByteArray();
    }
    @Before public void guard(){
        assertTrue(ctx.getPackageName().endsWith(".internal"));
        Assume.assumeTrue("Dedicated emulator upgrade only","yes".equals(InstrumentationRegistry.getArguments().getString("upgrade")));
    }
    private String syntheticPin(){
        String pin=InstrumentationRegistry.getArguments().getString("labPin");
        assertTrue(pin!=null&&pin.matches("[0-9]{8}"));
        return pin;
    }
    @Test public void seed()throws Exception{
        assertTrue(android.os.Build.HARDWARE.startsWith("ranchu")||android.os.Build.MODEL.contains("sdk"));
        assertFalse(PasscodeStore.configured(ctx));
        assertTrue(root.mkdir());
        String recovery=PasscodeStore.setup(ctx,syntheticPin());
        assertTrue(PasscodeStore.verifyRecovery(ctx,recovery));
        VaultFormat format=VaultCrypto.store();
        for(int i=0;i<names.length;i++){
            format.save(new ByteArrayInputStream(fixture(i)),new File(root,"case"+i+".nvy"),names[i],"application/octet-stream");
        }
        FileHubStore.toggleFav(ctx,"content://example/test","before.pdf");
        FileHubStore.recent(ctx,"content://example/test","before.pdf");
        assertTrue(ctx.getSharedPreferences("file_hub",0).edit().putString("ui_language","ar").putBoolean("frequency",true).commit());
        verify();
    }
    @Test public void afterReboot()throws Exception{
        verify();
        File dir=java.nio.file.Files.createTempDirectory(ctx.getCacheDir().toPath(),"postboot").toFile();
        VaultFormat format=VaultCrypto.store();
        File copy=new File(dir,"new.nvy");
        byte[] bytes=fixture(0);
        format.save(new ByteArrayInputStream(bytes),copy,"new.pdf","application/pdf");
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        assertEquals("new.pdf",format.load(copy,output)[0]);
        assertArrayEquals(bytes,output.toByteArray());
    }
    @Test public void verify()throws Exception{
        assertTrue(PasscodeStore.configured(ctx));
        assertTrue(PasscodeStore.verifyPin(ctx,syntheticPin()));
        assertEquals(100,root.listFiles(f->f.getName().endsWith(".nvy")).length);
        assertTrue(FileHubStore.fav(ctx).contains("content://example/test|before.pdf"));
        assertTrue(FileHubStore.recent(ctx).contains("before.pdf"));
        assertEquals("ar",ctx.getSharedPreferences("file_hub",0).getString("ui_language",""));
        assertTrue(ctx.getSharedPreferences("file_hub",0).getBoolean("frequency",false));
        java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        assertTrue(ks.containsAlias("NEXVARY_VAULT_KEY"));
        StringBuilder report=new StringBuilder();
        VaultFormat format=VaultCrypto.store();
        for(int i=0;i<names.length;i++){
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            assertEquals(names[i],format.load(new File(root,"case"+i+".nvy"),out)[0]);
            assertArrayEquals(fixture(i),out.toByteArray());
            for(byte b:MessageDigest.getInstance("SHA-256").digest(out.toByteArray()))report.append(String.format(Locale.ROOT,"%02x",b));
            report.append("  ").append(i).append('-').append(names[i]).append('\n');
        }
        try(PrintWriter w=new PrintWriter(new File(ctx.getCacheDir(),"upgrade159.sha256"))){w.print(report);}
    }
}
