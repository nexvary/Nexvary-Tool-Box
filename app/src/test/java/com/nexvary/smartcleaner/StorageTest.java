package com.nexvary.smartcleaner;
import static org.junit.Assert.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.Files;
import javax.crypto.*;
import java.security.MessageDigest;

public class StorageTest {
 @Rule public TemporaryFolder dir=new TemporaryFolder();
 SecretKey key;VaultFormat store;
 @Before public void setup()throws Exception{key=KeyGenerator.getInstance("AES").generateKey();store=new VaultFormat(key);}
 File save(String name,byte[] bytes)throws Exception{
    File f=new File(dir.getRoot(),UUID.randomUUID()+".nvy");
    store.save(new ByteArrayInputStream(bytes),f,name,"application/pdf");return f;
 }
 @Test public void arabicNamesAndDuplicateContents()throws Exception{
    int i=0;
    for(String n:new String[]{"بحث.pdf","ملف.pdf","ملف.pdf","بَحْث مُشَكَّل.pdf","ط".repeat(250)+".pdf"}){
        byte[] bytes=new byte[130010];new Random(++i).nextBytes(bytes);
        File f=save(n,bytes);ByteArrayOutputStream out=new ByteArrayOutputStream();
        assertArrayEquals(new String[]{n,"application/pdf"},store.load(f,out));assertArrayEquals(bytes,out.toByteArray());
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        assertArrayEquals(digest.digest(bytes),digest.digest(out.toByteArray()));
        System.out.println(n.substring(0,Math.min(20,n.length()))+" "+Base64.getEncoder().encodeToString(digest.digest(bytes)));
    }
    assertEquals(5,dir.getRoot().list().length);
 }
 @Test public void legacy()throws Exception{
    Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key);
    File f=dir.newFile("123_legacy.nvy");
    try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){
        out.writeInt(12);out.write(cipher.getIV());out.write(cipher.doFinal(new byte[]{4,5}));
    }
    ByteArrayOutputStream b=new ByteArrayOutputStream();store.load(f,b);assertArrayEquals(new byte[]{4,5},b.toByteArray());
 }
 @Test public void corruption()throws Exception{
    File f=save("ملف",new byte[90000]);byte[] raw=Files.readAllBytes(f.toPath());
    for(int offset:new int[]{4,40,100,raw.length-1}){
        raw[offset]^=1;Files.write(f.toPath(),raw);
        assertThrows(Exception.class,()->store.load(f,new ByteArrayOutputStream()));raw[offset]^=1;
    }
 }
 @Test public void interruptedImportCleansTemp()throws Exception{
    assertThrows(IOException.class,()->store.save(new InputStream(){public int read()throws IOException{throw new IOException();}},new File(dir.getRoot(),"x"),"x","x"));
    assertEquals(0,dir.getRoot().list().length);
 }
 @Test public void neverOverwrite()throws Exception{
    File f=save("a",new byte[]{1});byte[] old=Files.readAllBytes(f.toPath());
    assertThrows(IOException.class,()->store.save(new ByteArrayInputStream(new byte[]{2}),f,"a","a"));
    assertArrayEquals(old,Files.readAllBytes(f.toPath()));
 }
 @Test public void typedPreferences()throws Exception{
    Map<String,Object> m=Map.of("fav",Set.of("أ","ب"),"frequency",true,"i",123,"f",2.4f,"l",Long.MAX_VALUE,"list",List.of("a","b"),"text","false");
    assertEquals(m,BackupCodec.decode(BackupCodec.encode(m,key),key));
 }
 @Test public void invalidBackups()throws Exception{
    byte[] data=BackupCodec.encode(Map.of("frequency",true),key);
    assertThrows(Exception.class,()->BackupCodec.decode(data,KeyGenerator.getInstance("AES").generateKey()));
    assertThrows(Exception.class,()->BackupCodec.decode(Arrays.copyOf(data,data.length-1),key));
    data[3]++;assertThrows(IOException.class,()->BackupCodec.decode(data,key));
 }
 byte[] zip(String... names)throws Exception{
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    try(ZipOutputStream z=new ZipOutputStream(bytes)){for(String n:names){z.putNextEntry(new ZipEntry(n));z.write(1);z.closeEntry();}}
    return bytes.toByteArray();
 }
 @Test public void unsafeArchives()throws Exception{
    File dest=new File(dir.getRoot(),"result");
    for(String n:new String[]{"../escape","/root","a/../../x","a/../first","a\\b"}){
        assertThrows(IOException.class,()->ArchiveIO.unpack(new ByteArrayInputStream(zip("first",n)),dest));
        assertEquals(0,dir.getRoot().list().length);
    }
 }
 @Test public void archiveRoundTrip()throws Exception{
    File dest=new File(dir.getRoot(),"ok");
    assertEquals(2,ArchiveIO.unpack(new ByteArrayInputStream(zip("بحث.pdf","files/ملف.pdf")),dest));
    assertArrayEquals(new byte[]{1},Files.readAllBytes(new File(dest,"files/ملف.pdf").toPath()));
 }
 @Test public void sizeLimit()throws Exception{
    assertThrows(IOException.class,()->ArchiveIO.copy(new ByteArrayInputStream(new byte[12]),null,11));
 }
 @Test public void subtitles(){
    var cues=SrtParser.parse("1\r\n00:01:02,300 --> 00:01:03,240\r\n<i>سلام</i>\r\n\r\nbad");
    assertEquals(1,cues.size());assertEquals(62300,cues.get(0).start);assertEquals(63240,cues.get(0).end);assertEquals("سلام",cues.get(0).text);
 }

 @Test public void rejectIncompleteDirectoryAndAliases()throws Exception{
    byte[] data=zip("nested/بحث.pdf");
    for(int cut:new int[]{1,10,22,39}){
        File dest=new File(dir.getRoot(),"target");
        assertThrows(IOException.class,()->ArchiveIO.unpack(new ByteArrayInputStream(Arrays.copyOf(data,data.length-cut)),dest));
        assertFalse(dest.exists());
    }
    for(String name:new String[]{"nested/../ok","./file","dir//file","C:/untitled","x/".repeat(35)+"deep"}){
        assertThrows(IOException.class,()->ArchiveIO.unpack(new ByteArrayInputStream(zip(name)),new File(dir.getRoot(),"unsafe")));
    }
    assertEquals(0,dir.getRoot().list().length);
 }
 @Test public void interruptedExtractionAndExistingTarget()throws Exception{
    File original=dir.newFolder("out");
    File marker=new File(original,"ok");
    Files.write(marker.toPath(),new byte[]{7});
    byte[] data=zip("أ/empty","b");
    assertThrows(IOException.class,()->ArchiveIO.unpack(new ByteArrayInputStream(data),original));
    Thread.currentThread().interrupt();
    try{
        assertThrows(InterruptedIOException.class,()->ArchiveIO.unpack(new ByteArrayInputStream(data),new File(dir.getRoot(),"cancel")));
    }finally{Thread.interrupted();}
    assertArrayEquals(new byte[]{7},Files.readAllBytes(marker.toPath()));
    assertEquals(1,dir.getRoot().list().length);
 }
 @Test public void symlinkCleanupNeverTraversesTarget()throws Exception{
    File outside=dir.newFolder("keep");
    File stage=dir.newFolder("stage");
    Files.createSymbolicLink(new File(stage,"child").toPath(),outside.toPath());
    ArchiveIO.discard(stage);
    assertTrue(outside.exists());assertFalse(stage.exists());
 }
 @Test public void wrongKeyTruncationAndEmptyFile()throws Exception{
    for(int len:new int[]{0,65535,65536,65537,4*1024*1024}){
        byte[] data=new byte[len];new Random(len).nextBytes(data);
        File f=save("مُستَند 🌍",data);byte[] before=Files.readAllBytes(f.toPath());
        VaultFormat wrong=new VaultFormat(KeyGenerator.getInstance("AES").generateKey());
        assertThrows(Exception.class,()->wrong.load(f,OutputStream.nullOutputStream()));
        File cut=dir.newFile("cut"+len);
        Files.write(cut.toPath(),Arrays.copyOf(before,before.length-1));
        assertThrows(Exception.class,()->store.load(cut,OutputStream.nullOutputStream()));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        assertEquals("مُستَند 🌍",store.load(f,bytes)[0]);
        assertArrayEquals(data,bytes.toByteArray());assertArrayEquals(before,Files.readAllBytes(f.toPath()));
    }
 }
 @Test public void legacyEncryptedZipReadOnly()throws Exception{
    byte[] z=zip("ملف/عربي.pdf","a/file","b/file");
    Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
    File f=dir.newFile("987.nvy");
    try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){
        out.writeInt(12);out.write(c.getIV());out.write(c.doFinal(z));
    }
    byte[] before=Files.readAllBytes(f.toPath());
    ByteArrayOutputStream decoded=new ByteArrayOutputStream();
    assertEquals("legacy-987",store.load(f,decoded)[0]);assertArrayEquals(z,decoded.toByteArray());
    File dest=new File(dir.getRoot(),"restored");
    assertEquals(3,ArchiveIO.unpack(new ByteArrayInputStream(decoded.toByteArray()),dest));
    assertArrayEquals(new byte[]{1},Files.readAllBytes(new File(dest,"ملف/عربي.pdf").toPath()));
    assertArrayEquals(before,Files.readAllBytes(f.toPath()));
 }
 @Test public void lowSpaceAndBrokenDestinationNeverCommit()throws Exception{
    File f=save("a",new byte[70000]);byte[] raw=Files.readAllBytes(f.toPath());
    OutputStream out=new OutputStream(){public void write(int b)throws IOException{throw new IOException("simulated ENOSPC");}};
    assertThrows(IOException.class,()->store.load(f,out));
    assertArrayEquals(raw,Files.readAllBytes(f.toPath()));
 }
 @Test public void passwordsRespectBoundsAndRequestedClasses(){
    for(int i=0;i<50;i++){
        assertTrue(PasswordGenerator.generate(1,false).matches("[a-zA-Z0-9]{12}"));
        String password=PasswordGenerator.generate(100,true);
        assertEquals(64,password.length());assertTrue(password.matches(".*[^a-zA-Z0-9].*"));
    }
 }
}
