package com.nexvary.smartcleaner;

import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.widget.*;
import java.util.concurrent.*;

public class PdfTextSearchActivity extends BaseActivity {
    static final int PICK=9971;
    Uri uri;
    EditText query;
    TextView out;
    PdfSession session;
    PdfSession.Metrics metrics;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable delayed=this::run;
    private Future<?> task;
    private int generation;
    private boolean started;

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        setContentView(R.layout.activity_pdf_search);
        query=findViewById(R.id.pdfSearchQuery);
        out=findViewById(R.id.pdfSearchResult);
        out.setSaveEnabled(false);
        query.setSaveEnabled(false);
        out.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        findViewById(R.id.pickPdfSearch).setOnClickListener(v->{
            cancel();
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf");
            startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE),PICK);
        });
        findViewById(R.id.runPdfSearch).setOnClickListener(v->run());
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int a){}
            public void onTextChanged(CharSequence s,int i,int n,int a){}
            public void afterTextChanged(Editable s){
                if(!started)return;
                cancel();
                out.setText("");
                if(!s.toString().trim().isEmpty())main.postDelayed(delayed,350);
            }
        });
    }

    @Override protected void onActivityResult(int r,int c,Intent d){
        super.onActivityResult(r,c,d);
        if(r!=PICK||c!=RESULT_OK||d==null||d.getData()==null)return;
        clearSession();
        uri=d.getData();
        started=false;
        out.setText(R.string.ready_pdf158);
    }

    private void cancel(){
        ++generation;
        main.removeCallbacks(delayed);
        if(task!=null)task.cancel(true);
        task=null;
        metrics=null;
    }

    private void clearSession(){
        cancel();
        if(session!=null)session.close();
        session=null;
        out.setText("");
    }

    void run(){
        cancel();
        String needle=query.getText().toString().trim();
        if(uri==null||needle.isEmpty()){out.setText(R.string.required_pdf158);return;}
        if(session==null||!session.source.equals(uri)){
            clearSession();
            session=new PdfSession(uri);
        }
        started=true;
        final PdfSession current=session;
        final int id=generation;
        out.setOnLongClickListener(null);
        out.setText(R.string.working);
        task=worker.submit(()->{
            PdfSession.Metrics m=new PdfSession.Metrics();
            try{
                String result=current.run(this,needle,s->publish(id,s,null,false),m);
                publish(id,result,m,false);
            }catch(Exception|OutOfMemoryError e){
                publish(id,Issue158.describe(this,R.string.pdf_text_search,"TB-PDF",e),null,true);
            }
        });
    }

    private void publish(int id,String text,PdfSession.Metrics m,boolean error){
        main.post(()->{
            if(id!=generation||isDestroyed()||isFinishing()||!SessionGuard.unlocked)return;
            metrics=m;
            out.setText(text);
            if(error)Issue158.attach(out,text);
        });
    }

    @Override protected void onStop(){
        started=false;
        clearSession();
        super.onStop();
    }
    @Override protected void onDestroy(){
        clearSession();
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
