package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.widget.*;import java.io.*;import java.util.*;
public class MediaVaultActivity extends BaseActivity{
 static final int PICK=9951;LinearLayout list;ImageView preview;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_media_vault);list=findViewById(R.id.mediaVaultList);preview=findViewById(R.id.mediaVaultPreview);status=findViewById(R.id.mediaVaultStatus);findViewById(R.id.importMediaVault).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});if(b!=null&&b.getString("pending")!=null)pending=new File(dir(),b.getString("pending"));if(b!=null)exportName=b.getString("exportName");render();}
 File dir(){File d=new File(getFilesDir(),"media_vault");d.mkdirs();return d;}

 private File pending;private String exportName;
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(pending!=null){b.putString("pending",pending.getName());b.putString("exportName",exportName);}}
 @Override protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);
    if(c!=RESULT_OK||d==null){pending=null;return;}
    if(r==PICK+1&&pending!=null){
        File src=pending;pending=null;String name=exportName;
        work(status,()->{
            VaultExport.publish(this,src,d.getData(),name);
            return getString(R.string.export_ok);
        });return;
    }
    if(r!=PICK)return;
    ArrayList<Uri> us=new ArrayList<>();
    if(d.getClipData()!=null)for(int i=0;i<d.getClipData().getItemCount();i++)us.add(d.getClipData().getItemAt(i).getUri());
    else if(d.getData()!=null)us.add(d.getData());
    work(status,()->{
        int count=0;String reason="";
        for(Uri u:us){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            try(InputStream in=getContentResolver().openInputStream(u)){
                VaultCrypto.writer(this).save(in,new File(dir(),UUID.randomUUID()+".nvy"),FileTypeUtils.displayName(this,u),getContentResolver().getType(u));count++;
            }catch(InterruptedIOException stopped){throw stopped;}
            catch(Exception failure){reason="\n"+Issue158.describe(this,R.string.export_copy,"TB-VAULT",failure);}
        }
        runOnUiThread(this::render);
        return getString(R.string.file_count,count,us.size())+reason;
    });
 }
 void render(){
    list.removeAllViews();
    File[] files=dir().listFiles((d,n)->n.endsWith(".nvy"));
    if(files==null){status.setText(R.string.open_failed);return;}
    if(files.length==0){TextView t=new TextView(this);t.setText(R.string.vault_empty);list.addView(t);return;}
    Arrays.sort(files,(a,b)->Long.compare(b.lastModified(),a.lastModified()));
    for(File f:files){
        Button t=new Button(this);t.setText(R.string.working);list.addView(t);
        names.execute(()->{
            try{
                String[] meta=VaultCrypto.reader().load(f,null);
                runOnUiThread(()->{
                    t.setText(getString(R.string.pair157,meta[0],f.getName().substring(0,Math.min(6,f.getName().length()))));
                    t.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(meta[0]).setPositiveButton(R.string.export_copy,(a,b)->export(f,meta)).setNeutralButton(R.string.preview_image,(a,b)->show(f)).setNegativeButton(android.R.string.cancel,null).show());
                });
            }catch(Exception e){runOnUiThread(()->t.setText(e instanceof VaultFormat.UnsupportedFormat?R.string.version158:R.string.open_failed));}
        });
    }
 }
 private final java.util.concurrent.ExecutorService names=java.util.concurrent.Executors.newSingleThreadExecutor();
 @Override protected void onDestroy(){names.shutdownNow();super.onDestroy();}
 void export(File f,String[] meta){
    EditText input=new EditText(this);input.setText(meta[0]);input.setSingleLine();
    new AlertDialog.Builder(this).setTitle(R.string.export_copy).setMessage(R.string.export_note)
        .setView(input).setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.select_folder,(d,i)->{
            pending=f;exportName=VaultFormat.safe(input.getText().toString());
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),PICK+1);
        }).show();

 }

 @Override protected void onStop(){preview.setImageDrawable(null);super.onStop();}
 void show(File f){work(status,()->{
    if(f.length()>32L*1024*1024)throw new IOException();
    ByteArrayOutputStream stream=new ByteArrayOutputStream();VaultCrypto.decrypt(f,stream);
    Bitmap bm=ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(stream.toByteArray())),
        (decoder,info,source)->decoder.setTargetSampleSize(Math.max(1,(Math.max(info.getSize().getWidth(),info.getSize().getHeight())+1535)/1536)));
    runOnUiThread(()->{if(SessionGuard.unlocked&&!isDestroyed()&&hasWindowFocus())preview.setImageBitmap(bm);else bm.recycle();});return getString(R.string.media_decrypted_preview);
 });}
}
