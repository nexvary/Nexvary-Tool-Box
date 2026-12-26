package com.nexvary.smartcleaner;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import javax.crypto.KeyGenerator;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class Preservation158Test {
    @Rule public TemporaryFolder dir=new TemporaryFolder();
    private static String digest(byte[] b)throws Exception{
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
    }
    @Test public void manifestBeforeEncryption()throws Exception{
        File reports=new File("build/reports/159");
        Files.createDirectories(reports.toPath());
        File assets=new File("src/androidTest/assets");
        VaultFormat store=new VaultFormat(KeyGenerator.getInstance("AES").generateKey());
        for(int n:new int[]{6,10,100,500,1000}){
            File work=dir.newFolder("cases"+n);
            String[] names={"تجربة.txt","test.png","sample.docx","tone.m4a","1.pdf","تجربة.txt"};
            File manifest=new File(reports,"before-"+n+".tsv");
            try(PrintWriter w=new PrintWriter(manifest,"UTF-8")){
                for(int i=0;i<n;i++){
                    String name=names[i%6];
                    byte[] b=name.endsWith("txt")?("مرحبا 🌐 "+i).getBytes("UTF-8"):Files.readAllBytes(new File(assets,name).toPath());
                    Path src=work.toPath().resolve(i+"-"+name);
                    Files.write(src,b);
                    w.println(src.getFileName()+"\t"+name+"\t"+b.length+"\t"+digest(b));
                }
            }
            List<String> entries=Files.readAllLines(manifest.toPath());
            assertEquals(n,entries.size());
            File after=new File(reports,"after-"+n+".tsv");
            try(PrintWriter w=new PrintWriter(after,"UTF-8")){
                for(String row:entries){
                    String[] spec=row.split("\t");
                    File src=new File(work,spec[0]),encrypted=new File(work,spec[0]+".nvy");
                    try(InputStream in=new FileInputStream(src)){store.save(in,encrypted,spec[1],"application/octet-stream");}
                    ByteArrayOutputStream recovered=new ByteArrayOutputStream();
                    String name=store.load(encrypted,recovered)[0];
                    String verified=spec[0]+"\t"+name+"\t"+recovered.size()+"\t"+digest(recovered.toByteArray());
                    assertEquals(row,verified);
                    assertEquals(spec[3],digest(Files.readAllBytes(src.toPath())));
                    w.println(verified);
                }
            }
            assertEquals(entries,Files.readAllLines(after.toPath()));
        }
    }
    @Test public void missingKeyGuardAndUnknownVersion()throws Exception{
        File internal=dir.newFolder(),external=dir.newFolder();
        assertFalse(VaultFormat.hasPreviousData(internal,external));
        for(String path:new String[]{"vault","media_vault","Secure Archives"}){
            File folder=new File(path.contains(" ")?external:internal,path);
            assertTrue(folder.mkdir());
            File legacy=new File(folder,path.contains(" ")? "old.nva":"old.nvy");
            byte[] unknown={78,86,89,50};
            Files.write(legacy.toPath(),unknown);
            assertTrue(VaultFormat.hasPreviousData(internal,external));
            try{new VaultFormat(KeyGenerator.getInstance("AES").generateKey()).load(legacy,null);fail();}
            catch(VaultFormat.UnsupportedFormat expected){assertArrayEquals(unknown,Files.readAllBytes(legacy.toPath()));}
            Files.delete(legacy.toPath());
        }
    }
    @Test public void nestedArchivesAndAdmissionLimit()throws Exception{
        for(int n:new int[]{10,100,1000,10000}){
            File zip=dir.newFile(),out=new File(dir.getRoot(),"restored-"+n);
            try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(zip))){
                z.putNextEntry(new ZipEntry("empty/"));z.closeEntry();
                for(int i=0;i<n;i++){
                    z.putNextEntry(new ZipEntry("مجلد/Ω/"+i));
                    z.write(("ملف"+i).getBytes("UTF-8"));z.closeEntry();
                }
            }
            try(InputStream in=new FileInputStream(zip)){
                if(n==10000){
                    try{ArchiveIO.unpack(in,out);fail();}
                    catch(IOException expected){assertFalse(out.exists());}
                }else{
                    assertEquals(n,ArchiveIO.unpack(in,out));
                    assertTrue(new File(out,"empty").isDirectory());
                    for(int i=0;i<n;i++)assertEquals("ملف"+i,new String(Files.readAllBytes(out.toPath().resolve("مجلد/Ω/"+i)),"UTF-8"));
                }
            }
        }
    }
    @Test public void cancelEmptyAtCommit()throws Exception{
        VaultFormat format=new VaultFormat(KeyGenerator.getInstance("AES").generateKey());
        File f=new File(dir.getRoot(),"empty.nvy");
        Thread.currentThread().interrupt();
        try{format.save(new ByteArrayInputStream(new byte[0]),f,"empty","text/plain");fail();}
        catch(InterruptedIOException expected){assertFalse(f.exists());}
        finally{Thread.interrupted();}
        assertEquals(0,dir.getRoot().list().length);
    }
    @Test public void subtitleIntegrity()throws Exception{
        String s="2\n00:00:04,000 --> 00:00:05,300\nHello\n\n1\n00:00:02,500 --> 00:00:03,000\nمرحبا";
        var cues=SrtParser.read(new ByteArrayInputStream(s.getBytes("UTF-8")));
        assertEquals(2,cues.size());assertEquals(2500,cues.get(0).start);assertEquals("مرحبا",cues.get(0).text);
        assertEquals(5300,cues.get(1).end);assertEquals("Hello",cues.get(1).text);
        for(byte[] bad:new byte[][]{new byte[0],{(byte)255},"00:00:62,200 --> 00:00:01,000\nx".getBytes("UTF-8"),new byte[4194305]}){
            try{SrtParser.read(new ByteArrayInputStream(bad));fail();}
            catch(IOException expected){}
        }
    }
}
