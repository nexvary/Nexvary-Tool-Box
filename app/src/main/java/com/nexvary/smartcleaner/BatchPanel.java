package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.TextView;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

final class BatchPanel {
    private static final int INPUT=16401,OUTPUT=16402;
    private static final String[] EXT={"jpg","png","webp"};
    private static final Bitmap.CompressFormat[] FORMATS={Bitmap.CompressFormat.JPEG,Bitmap.CompressFormat.PNG,Bitmap.CompressFormat.WEBP};
    private final Activity page;
    private final TextView status;
    private final Button start,quick;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Runnable tick=this::update;
    private final int widthId;
    private int width,format;
    private Uri destination;
    private BatchPlan<Uri> plan;
    private List<Uri> selected;
    private AlertDialog progress;
    private volatile boolean destroyed;

    BatchPanel(Activity page,TextView status,int quickId,int widthId){
        this.page=page;
        this.status=status;
        this.widthId=widthId;
        quick=page.findViewById(quickId);
        start=page.findViewById(R.id.batchAdvanced164);
        start.setOnClickListener(v->choose());
    }

    void save(android.os.Bundle state){
        state.putInt("batchWidth",width);
        state.putInt("batchFormat",format);
    }
    void restore(android.os.Bundle state){
        width=state.getInt("batchWidth");
        format=state.getInt("batchFormat");
    }

    private void choose(){
        if(plan!=null&&!plan.finished)return;
        try{
            width=widthId==0?0:Integer.parseInt(((TextView)page.findViewById(widthId)).getText().toString().trim());
            if(widthId!=0 && (width<1||width>5000))throw new NumberFormatException();
        }catch(NumberFormatException invalid){status.setText(R.string.width164);return;}
        new AlertDialog.Builder(page).setTitle(R.string.format164)
            .setItems(new String[]{"JPEG","PNG","WebP"},(d,i)->{
                format=i;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                        .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
                try {page.startActivityForResult(pick,INPUT);}
                catch(android.content.ActivityNotFoundException ex){status.setText(R.string.open_failed);}
            }).show();
    }
    boolean result(int request,int result,Intent data){
        if(request!=INPUT && request!=OUTPUT)return false;
        if(result!=Activity.RESULT_OK || data==null)return true;
        if(request==INPUT){
            LinkedHashSet<Uri> items=new LinkedHashSet<>();
            if(data.getClipData()!=null){
                for(int n=0;n<data.getClipData().getItemCount();n++)items.add(data.getClipData().getItemAt(n).getUri());
            }else items.add(data.getData());
            for(Uri uri:items)if(uri==null || !"content".equals(uri.getScheme())){
                status.setText(R.string.open_failed);return true;
            }
            if(items.isEmpty())return true;
            selected=new ArrayList<>(items);
            try{page.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION),OUTPUT);}
            catch(android.content.ActivityNotFoundException ex){status.setText(R.string.open_failed);}
        }else{
            destination=data.getData();
            if(destination==null||!DocumentsContract.isTreeUri(destination)||selected==null){
                status.setText(R.string.open_failed);return true;
            }
            preview(selected);
        }
        return true;
    }

    private void enabled(boolean value){start.setEnabled(value);quick.setEnabled(value);}
    private void preview(List<Uri> items){
        enabled(false);
        status.setText(R.string.working);
        worker.execute(()->{
            long total=0;
            int unknown=0;
            for(Uri uri:items){
                if(destroyed||Thread.currentThread().isInterrupted())return;
                try(Cursor c=page.getContentResolver().query(uri,new String[]{OpenableColumns.SIZE},null,null,null)){
                    if(c!=null&&c.moveToFirst()&&!c.isNull(0)&&c.getLong(0)>=0)total=Math.addExact(total,c.getLong(0));
                    else unknown++;
                }catch(RuntimeException failure){unknown++;}
            }
            String preview=page.getString(R.string.preview164,items.size(),FormatUtils.bytes(total),unknown,
                    EXT[format],width==0?page.getString(R.string.auto164):Integer.toString(width),
                    DocumentsContract.getTreeDocumentId(destination));
            page.runOnUiThread(()->{
                if(destroyed||page.isFinishing())return;
                enabled(true);
                status.setText(R.string.ready164);
                if(!SessionGuard.unlocked||page.isChangingConfigurations())return;
                new AlertDialog.Builder(page).setTitle(R.string.batch164).setMessage(preview)
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(R.string.begin164,(d,w)->{if(SessionGuard.unlocked)begin(items);}).show();
            });
        });
    }

    private void begin(List<Uri> items){
        enabled(false);
        plan=new BatchPlan<>(items);
        progress=new AlertDialog.Builder(page).setTitle(R.string.batch164).setMessage(page.getString(R.string.working))
                .setCancelable(false).setNeutralButton(R.string.pause161,null)
                .setNegativeButton(android.R.string.cancel,null).show();
        progress.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            plan.control.pause(!plan.control.paused());
            ((Button)v).setText(plan.control.paused()?R.string.resume161:R.string.pause161);
        });
        progress.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{
            plan.control.cancel();
            v.setEnabled(false);
            progress.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        });
        worker.execute(()->plan.run(uri->convert(page,uri,destination,width,format)));
        update();
    }

    static String convert(android.content.Context ctx,Uri source,Uri destination,int width,int format)throws Exception{
        File cache=new File(ctx.getCacheDir(),"batch164");
        File temp=ImageBatch.convert(ctx,source,cache,width,FORMATS[format],90,EXT[format]);
        try{
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inSampleSize=8;
            Bitmap check=BitmapFactory.decodeFile(temp.getPath(),opts);
            if(check==null)throw new IOException();
            check.recycle();
            String mime=format==0?"image/jpeg":"image/"+EXT[format];
            if(!mime.equals(opts.outMimeType))throw new IOException();
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(InputStream input=new DigestInputStream(new FileInputStream(temp),digest)){
                if(ArchiveIO.copy(input,null,temp.length())!=temp.length())throw new IOException();
            }
            Uri output=VaultExport.publishFile(ctx,temp,destination,temp.getName(),mime,digest.digest());
            try{return FileTypeUtils.displayName(ctx,output);}
            catch(RuntimeException unavailable){return temp.getName();}
        }finally{temp.delete();}
    }

    private void update(){
        if(destroyed)return;
        if(!plan.finished){
            progress.setMessage(page.getString(R.string.progress164,plan.completed,plan.inputs.size())
                    +"\n"+page.getString(plan.control.cancelled()?R.string.cancelling161:
                        plan.control.paused()?R.string.boundary164:R.string.boundary_hint164));
            status.postDelayed(tick,300);
            return;
        }
        progress.dismiss();
        enabled(true);
        StringBuilder report=new StringBuilder(page.getString(R.string.batch_report,plan.successful,plan.failed,
                plan.inputs.size()-plan.completed));
        for(int i=0;i<plan.results.size();i++){
            String name=plan.results.get(i);
            report.append("\n").append(page.getString(R.string.batch_entry,i+1,name==null?page.getString(R.string.open_failed):name));
        }
        status.setText(report);
        if(!plan.retry.isEmpty()&&SessionGuard.unlocked&&!page.isFinishing())
            new AlertDialog.Builder(page).setTitle(R.string.retry164).setMessage(R.string.retry_hint164)
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(R.string.retry164,(d,w)->preview(plan.retry)).show();
    }
    void destroy(){
        destroyed=true;
        status.removeCallbacks(tick);
        if(plan!=null)plan.control.cancel();
        if(progress!=null)progress.dismiss();
        worker.shutdown();
    }
}
