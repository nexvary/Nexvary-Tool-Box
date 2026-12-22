package com.nexvary.smartcleaner;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.crypto.KeyGenerator;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class Transactional159Test {
 @Rule public TemporaryFolder temp=new TemporaryFolder();
 @Test public void interruptedCopyKeepsSourceAndRetryWorks()throws Exception{
    VaultFormat vault=new VaultFormat(KeyGenerator.getInstance("AES").generateKey());
    byte[] bytes=new byte[160123];new Random(159).nextBytes(bytes);
    File dir=temp.newFolder(), source=new File(dir,"مصدر"), target=new File(dir,"copy.nvy");
    Files.write(source.toPath(),bytes);
    for(int boundary:new int[]{0,1,65535,65536,131072,bytes.length}){
        try(InputStream in=new FilterInputStream(new FileInputStream(source)){
            int left=boundary;
            public int read(byte[] b,int start,int length)throws IOException{
                if(left==0)throw new IOException("fixture");
                int n=super.read(b,start,Math.min(left,length));left-=n;return n;
            }
        }){
            vault.save(in,target,"أ","text/plain");fail();
        }catch(IOException expected){assertEquals("fixture",expected.getMessage());}
        assertArrayEquals(bytes,Files.readAllBytes(source.toPath()));
        assertArrayEquals(new String[]{"مصدر"},dir.list());
    }
    vault.save(new ByteArrayInputStream(bytes),target,"أ","text/plain");
    ByteArrayOutputStream recovered=new ByteArrayOutputStream();
    assertEquals("أ",vault.load(target,recovered)[0]);assertArrayEquals(bytes,recovered.toByteArray());
 }
 @Test public void copyDoesNotReplaceExistingOutput()throws Exception{
    File dest=temp.newFile();byte[] b={7,8,9};Files.write(dest.toPath(),b);
    VaultFormat vault=new VaultFormat(KeyGenerator.getInstance("AES").generateKey());
    try{vault.save(new ByteArrayInputStream(b),dest,"file",null);fail();}
    catch(FileAlreadyExistsException expected){assertArrayEquals(b,Files.readAllBytes(dest.toPath()));}
 }
}
