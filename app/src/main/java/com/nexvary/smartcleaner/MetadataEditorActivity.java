package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import androidx.exifinterface.media.ExifInterface;import android.widget.*;import java.io.*;
public class MetadataEditorActivity extends BaseActivity{
 static final int PICK=9801;Uri uri;EditText desc,artist,copyright;TextView out;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_metadata_editor);desc=findViewById(R.id.metaDescription);artist=findViewById(R.id.metaArtist);copyright=findViewById(R.id.metaCopyright);out=findViewById(R.id.metaStatus);findViewById(R.id.pickMetadataImage).setOnClickListener(v->{if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/jpeg");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});findViewById(R.id.saveMetadataCopy).setOnClickListener(v->save());}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null)return;uri=d.getData();inspect();}
 private boolean busy;
 private final String[] tags={ExifInterface.TAG_IMAGE_DESCRIPTION,ExifInterface.TAG_ARTIST,ExifInterface.TAG_COPYRIGHT};
 void inspect(){
    if(uri==null||busy)return;
    busy=true;
    Uri selected=uri;
    uri=null;
    desc.setText("");artist.setText("");copyright.setText("");
    work(out,()->{
        try(InputStream input=getContentResolver().openInputStream(selected)){
            ExifInterface x=new ExifInterface(input);
            String a=x.getAttribute(tags[0]),b=x.getAttribute(tags[1]),c=x.getAttribute(tags[2]);
            String name=FileTypeUtils.displayName(this,selected);
            runOnUiThread(()->{
                if(isDestroyed())return;
                desc.setText(a);artist.setText(b);copyright.setText(c);uri=selected;
            });
            return name;
        }finally{runOnUiThread(()->busy=false);}
    });
 }
 void save(){
    if(busy)return;
    Uri selected=uri;
    if(selected==null){out.setText(R.string.open_failed);return;}
    String[] values={desc.getText().toString(),artist.getText().toString(),copyright.getText().toString()};
    busy=true;
    work(out,()->{
        try{return writeCopy(selected,values);}
        finally{runOnUiThread(()->busy=false);}
    });
 }
 String writeCopy(Uri selected,String[] values)throws Exception{
    File root=getExternalFilesDir(null);
    if(root==null)throw new IOException();
    File dir=new File(root,"Metadata Edited");
    if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
    File target=new File(dir,"meta_"+java.util.UUID.randomUUID()+".jpg");
    File f=File.createTempFile("image-",".part",dir);
    try{
        try(InputStream in=getContentResolver().openInputStream(selected);OutputStream o=new FileOutputStream(f)){
            ArchiveIO.copy(in,o,128L<<20);
        }
        android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
        options.inJustDecodeBounds=true;
        android.graphics.BitmapFactory.decodeFile(f.getPath(),options);
        if(!"image/jpeg".equals(options.outMimeType)||options.outWidth<=0||options.outHeight<=0)throw new IOException();
        int w=options.outWidth,h=options.outHeight;
        ExifInterface x=new ExifInterface(f.getPath());
        for(int i=0;i<tags.length;i++)x.setAttribute(tags[i],values[i].isEmpty()?null:values[i]);
        x.saveAttributes();
        ExifInterface check=new ExifInterface(f.getPath());
        for(int i=0;i<tags.length;i++)if(!values[i].equals(java.util.Objects.toString(check.getAttribute(tags[i]),"")))throw new IOException();
        android.graphics.BitmapFactory.decodeFile(f.getPath(),options);
        if(w!=options.outWidth||h!=options.outHeight||Thread.currentThread().isInterrupted())throw new IOException();
        java.nio.file.Files.move(f.toPath(),target.toPath());
        return getString(R.string.saved_to,target.getAbsolutePath());
    }finally{f.delete();}
 }
}
