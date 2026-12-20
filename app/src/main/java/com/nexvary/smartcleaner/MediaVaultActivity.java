package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.widget.*;import java.io.*;import java.util.*;
public class MediaVaultActivity extends BaseActivity{
 static final int PICK=9951;LinearLayout list;ImageView preview;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_media_vault);list=findViewById(R.id.mediaVaultList);preview=findViewById(R.id.mediaVaultPreview);status=findViewById(R.id.mediaVaultStatus);findViewById(R.id.importMediaVault).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});if(b!=null&&b.getString("pending")!=null)pending=new File(dir(),b.getString("pending"));render();}
 File dir(){File d=new File(getFilesDir(),"media_vault");d.mkdirs();return d;}

 private File pending;
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(pending!=null)b.putString("pending",pending.getName());}
 @Override protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);
    if(c!=RESULT_OK||d==null){pending=null;return;}
    if(r==PICK+1&&pending!=null){
        File src=pending;pending=null;
        work(status,()->{
            File tmp=File.createTempFile("nv-", ".part",getCacheDir());
            try{
                try(OutputStream out=new FileOutputStream(tmp)){VaultCrypto.decrypt(src,out);}
                try(InputStream in=new FileInputStream(tmp);OutputStream out=getContentResolver().openOutputStream(d.getData(),"w")){
                    ArchiveIO.copy(in,out,tmp.length());
                }catch(Exception failure){
                    try{android.provider.DocumentsContract.deleteDocument(getContentResolver(),d.getData());}catch(Exception ignored){}
                    throw failure;
                }
                return getString(R.string.export_ok);
            }finally{tmp.delete();}
        });return;
    }
    if(r!=PICK)return;
    ArrayList<Uri> us=new ArrayList<>();
    if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());
    else if(d.getData()!=null)us.add(d.getData());
    work(status,()->{
        int count=0;
        for(Uri u:us){
            if(Thread.currentThread().isInterrupted())break;
            try(InputStream in=getContentResolver().openInputStream(u)){
                VaultCrypto.store().save(in,new File(dir(),UUID.randomUUID()+".nvy"),FileTypeUtils.displayName(this,u),getContentResolver().getType(u));count++;
            }catch(Exception ignored){}
        }
        runOnUiThread(this::render);
        return getString(R.string.file_count,count,us.size());
    });
 }
 void render(){
    list.removeAllViews();
    File[] files=dir().listFiles((d,n)->n.endsWith(".nvy"));
    if(files==null||files.length==0){TextView t=new TextView(this);t.setText(R.string.vault_empty);list.addView(t);return;}
    Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
    for(File f:files){
        Button t=new Button(this);t.setText(R.string.working);list.addView(t);
        names.execute(()->{
            try{
                String[] meta=VaultCrypto.store().load(f,null);
                runOnUiThread(()->{
                    t.setText(meta[0]+" · "+f.getName().substring(0,Math.min(6,f.getName().length())));
                    t.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(meta[0]).setPositiveButton(R.string.export_copy,(a,b)->export(f,meta)).setNeutralButton(R.string.preview_image,(a,b)->show(f)).setNegativeButton(android.R.string.cancel,null).show());
                });
            }catch(Exception e){runOnUiThread(()->t.setText(R.string.open_failed));}
        });
    }
 }
 private final java.util.concurrent.ExecutorService names=java.util.concurrent.Executors.newSingleThreadExecutor();
 @Override protected void onDestroy(){names.shutdownNow();super.onDestroy();}
 void export(File f,String[] meta){
    pending=f;
    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
        .setType(meta[1]).putExtra(Intent.EXTRA_TITLE,meta[0]),PICK+1);
 }

 void show(File f){work(status,()->{
    if(f.length()>32L*1024*1024)throw new IOException();
    ByteArrayOutputStream stream=new ByteArrayOutputStream();VaultCrypto.decrypt(f,stream);
    Bitmap bm=ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(stream.toByteArray())),
        (decoder,info,source)->decoder.setTargetSampleSize(Math.max(1,(Math.max(info.getSize().getWidth(),info.getSize().getHeight())+1535)/1536)));
    runOnUiThread(()->preview.setImageBitmap(bm));return getString(R.string.media_decrypted_preview);
 });}
}
