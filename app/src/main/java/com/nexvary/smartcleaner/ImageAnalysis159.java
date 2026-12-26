package com.nexvary.smartcleaner;
import android.app.Activity;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.TextView;
import java.util.concurrent.*;
import java.util.function.*;

/** A single pending image per screen. Never publish results into a replacement selection. */
final class ImageAnalysis159 {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private int revision;
    <T> void load(Activity owner,Uri uri,TextView status,Function<Bitmap,T> compute,Consumer<T> display){
        if(pending!=null)pending.cancel(true);
        int request=++revision;
        status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setText(R.string.working);
        pending=worker.submit(()->{
            try{
                Bitmap input=ImageBatch.editor(owner,uri);
                T value;
                try{value=compute.apply(input);}finally{input.recycle();}
                owner.runOnUiThread(()->{
                    if(request!=revision||owner.isFinishing()||owner.isDestroyed())return;
                    status.setText("");
                    display.accept(value);
                });
            }catch(Exception|OutOfMemoryError failure){
                owner.runOnUiThread(()->{
                    if(request==revision&&!owner.isFinishing()&&!owner.isDestroyed())status.setText(R.string.open_failed);
                });
            }
        });
    }
    void close(){++revision;worker.shutdownNow();}
}
