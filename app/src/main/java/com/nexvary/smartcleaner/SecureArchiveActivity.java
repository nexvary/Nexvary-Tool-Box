package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.zip.*;
public class SecureArchiveActivity extends BaseActivity{
 static final int PICK=9201,RESTORE=9202;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_secure_archive);status=findViewById(R.id.archiveStatus);findViewById(R.id.createSecureArchive).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});
 findViewById(R.id.restoreSecureArchive).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,RESTORE);});}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;if(r==RESTORE){restore(d.getData());return;}if(r!=PICK)return;ArrayList<Uri> us=new ArrayList<>();if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());else if(d.getData()!=null)us.add(d.getData());
 work(status,()->{
    File zip=File.createTempFile("nv-",".part",getCacheDir());
    try{
        if(us.size()>2048||us.isEmpty())throw new IOException();
        long left=ArchiveIO.LIMIT;
        try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(zip))){
            HashSet<String> names=new HashSet<>();
            for(Uri u:us){
                String base=VaultFormat.safe(FileTypeUtils.displayName(this,u));String n=base;int k=1;
                while(!names.add(n))n=k+++"_"+base;
                z.putNextEntry(new ZipEntry(n));
                try(InputStream input=getContentResolver().openInputStream(u)){left-=ArchiveIO.copy(input,z,left);}
                z.closeEntry();
            }
        }
        File dir=new File(getExternalFilesDir(null),"Secure Archives");dir.mkdirs();
        File out=new File(dir,UUID.randomUUID()+".nva");
        try(InputStream input=new FileInputStream(zip)){VaultCrypto.writer(this).save(input,out,"payload.zip","application/zip");}
        return getString(R.string.saved_to,out.getAbsolutePath());
    }finally{zip.delete();}
 });
 }
 void restore(Uri u){work(status,()->{
    File src=File.createTempFile("nv-",".part",getCacheDir());
    try{
        try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(src)){
            ArchiveIO.copy(in,out,ArchiveIO.LIMIT+16777216);
        }
        File zip=File.createTempFile("nv-",".part",getCacheDir());
        try{
            try(OutputStream out=new FileOutputStream(zip)){VaultCrypto.decrypt(src,out);}
            File dest=new File(getExternalFilesDir(null),"Secure Archive Restored/"+UUID.randomUUID());
            try(InputStream in=new FileInputStream(zip)){
                return getString(R.string.archive_restored,ArchiveIO.unpack(in,dest),dest.getAbsolutePath());
            }
        }finally{zip.delete();}
    }finally{src.delete();}
 });}
}
