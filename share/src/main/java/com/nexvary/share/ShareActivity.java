package com.nexvary.share;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.provider.MediaStore;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.content.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

public final class ShareActivity extends Activity {
    private static final int QR=1,FILE=2;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean ar,busy;
    private Button choose,stop;
    private TextView message;
    private volatile Pair peer;
    private volatile boolean cancelled;
    private long started;

    private String t(String english,String arabic){return ar?arabic:english;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(LinearLayout box,String text,int size,int color){
        TextView view=new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0,dp(8),0,dp(12));
        box.addView(view);
        return view;
    }
    private Button action(LinearLayout box,String text,View.OnClickListener click){
        Button button=new Button(this);
        button.setText(text);
        button.setPadding(dp(12),dp(14),dp(12),dp(14));
        button.setAllCaps(false);
        button.setMinHeight(dp(52));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff006475));
        button.setTextColor(Color.WHITE);
        button.setOnClickListener(click);
        box.addView(button);
        return button;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ar="ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        ScrollView root=new ScrollView(this);
        root.setBackgroundColor(0xfff2f6fa);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(26),dp(22),dp(20));
        root.addView(box);
        label(box,"NEXVARY",15,0xff006475).setLetterSpacing(.12f);
        label(box,t("Local transfer","النقل المحلي"),27,0xff142c41).setAccessibilityHeading(true);
        label(box,t("On your Windows computer open NEXVARY Share. Choose a file or a new destination, then select a clear picture of its private QR here. Only use a code you saw on the other device. Do not share or sync that picture.",
                "افتح NEXVARY Share على حاسوب Windows. اختر ملفًا أو وجهة جديدة، ثم اختر هنا صورة واضحة لرمز QR الخاص الذي شاهدته بنفسك على الجهاز الآخر. لا ترسل صورة الرمز أو تزامنها."),17,0xff344d65);
        label(box,t("One file up to 512 MiB. Received files use a new name in Downloads. Keep both screens open.",
                "ملف واحد حتى ٥١٢ ميبيبايت. يُحفظ الملف المستلم باسم جديد في التنزيلات. أبقِ الشاشتين مفتوحتين."),16,0xff344d65);
        choose=action(box,t("Choose QR picture","اختيار صورة الرمز"),v->pick(QR));
        message=label(box,"",16,0xff142c41);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        stop=action(box,t("Cancel transfer","إلغاء النقل"),v->cancel());
        stop.setVisibility(View.GONE);
        setContentView(root);
    }
    private void pick(int code){
        Intent open=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(code==QR?"image/*":"*/*")
                .addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(open,code);}
        catch(ActivityNotFoundException error){finishJob(false,"");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null){peer=null;return;}
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())||busy)return;
        if(request==QR){
            peer=null;
            choose.setEnabled(false);
            message.setText(t("Reading code…","قراءة الرمز…"));
            worker.execute(()->{
                try{
                    Pair parsed=new Pair(readCode(uri));
                    if(parsed.host.startsWith("127."))throw new IOException();
                    runOnUiThread(()->confirm(parsed));
                }catch(Exception|OutOfMemoryError error){runOnUiThread(()->finishJob(false,""));}
            });
        }else if(request==FILE&&peer!=null&&!peer.download)transfer(uri);
        else finishJob(false,"");
    }
    private String readCode(Uri uri)throws Exception{
        Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,src)->{
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int length=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
            decoder.setTargetSampleSize(Math.max(1,(length+1599)/1600));
        });
        try{
            int w=bitmap.getWidth(),h=bitmap.getHeight();
            int[] pixels=new int[w*h];
            bitmap.getPixels(pixels,0,w,0,0,w,h);
            BinaryBitmap input=new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w,h,pixels)));
            return new QRCodeReader().decode(input).getText();
        }finally{bitmap.recycle();}
    }
    private void confirm(Pair parsed){
        if(isDestroyed()||isFinishing())return;
        choose.setEnabled(true);
        message.setText("");
        new AlertDialog.Builder(this).setTitle(parsed.host)
            .setMessage(parsed.download?t("Receive this many bytes into Downloads? ","استلام هذا العدد من البايتات في التنزيلات؟ ")+parsed.size:
                t("Choose one file to send to this computer?","اختيار ملف واحد لإرساله إلى هذا الحاسوب؟"))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,w)->{
                peer=parsed;
                if(parsed.download)transfer(null);else pick(FILE);
            }).show();
    }
    private final Runnable tick=new Runnable(){
        public void run(){
            if(!busy||peer==null)return;
            long seconds=(SystemClock.elapsedRealtime()-started)/1000;
            message.setText(String.format(ar?new Locale("ar"):Locale.ENGLISH,
                    t("Bytes processed in this step · %,d\nElapsed · %d s","البايتات المعالجة في الخطوة الحالية · %,d\nالمدة · %d ث"),
                    peer.progress,seconds));
            message.postDelayed(this,1000);
        }
    };
    private void transfer(Uri source){
        Pair session=peer;
        cancelled=false;
        busy=true;
        choose.setEnabled(false);
        stop.setVisibility(View.VISIBLE);
        started=SystemClock.elapsedRealtime();
        tick.run();
        worker.execute(()->{
            try{
                String name="";
                if(session.download)name=receive(session);
                else{
                    String digest;
                    try(InputStream in=getContentResolver().openInputStream(source)){digest=session.copy(in,null,-1);}
                    long size=session.progress;
                    try(InputStream in=getContentResolver().openInputStream(source)){session.send(in,size,digest);}
                }
                String result=name;
                runOnUiThread(()->finishJob(true,result));
            }catch(Exception error){runOnUiThread(()->finishJob(false,""));}
        });
    }
    private String receive(Pair session)throws Exception{
        ContentResolver cr=getContentResolver();
        ContentValues values=new ContentValues();
        String name="NEXVARY-"+UUID.randomUUID()+".bin";
        values.put(MediaStore.Downloads.DISPLAY_NAME,name);
        values.put(MediaStore.Downloads.MIME_TYPE,"application/octet-stream");
        values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri stage=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
        if(stage==null)throw new IOException();
        boolean published=false;
        try{
            try(OutputStream output=cr.openOutputStream(stage)){
                if(output==null)throw new IOException();
                session.receive(output);
            }
            try(InputStream input=cr.openInputStream(stage)){session.verify(input);}
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING,0);
            if(cancelled||cr.update(stage,values,null,null)!=1)throw new IOException();
            published=true;
            return name;
        }finally{
            if(!published)try{cr.delete(stage,MediaStore.Downloads.IS_PENDING+"=1",null);}catch(Exception ignored){}
        }
    }
    private void finishJob(boolean ok,String name){
        if(isDestroyed()||isFinishing())return;
        busy=false;
        peer=null;
        message.removeCallbacks(tick);
        choose.setEnabled(true);
        stop.setVisibility(View.GONE);
        message.setText(ok?t("Transfer verified. ","تم التحقق من النقل. ")+name:
                t("No verified transfer. Check the code, time, access and destination before retrying.",
                        "لم يتم تأكيد النقل. تحقق من الرمز والوقت والصلاحيات والوجهة قبل الإعادة."));
    }
    private void cancel(){
        cancelled=true;
        Pair session=peer;
        if(session!=null)new Thread(session::cancel,"cancel-transfer").start();
    }
    @Override protected void onDestroy(){
        cancel();
        message.removeCallbacks(tick);
        worker.shutdownNow();
        super.onDestroy();
    }
}
