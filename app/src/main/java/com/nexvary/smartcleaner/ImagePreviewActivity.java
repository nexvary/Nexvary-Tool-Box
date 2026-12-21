package com.nexvary.smartcleaner;

import android.content.Intent;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;

public final class ImagePreviewActivity extends BaseActivity {
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_image_preview);
        ImageView photo=findViewById(R.id.photoView);
        Button edit=findViewById(R.id.editCopy);
        Uri uri=getIntent().getData();
        edit.setEnabled(false);
        edit.setText(UiPolish.arabic(edit)?"تعديل نسخة":"Edit a copy");
        edit.setOnClickListener(v->startActivity(new Intent(this,ImageToolsActivity.class)
                .setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
        new Thread(()->{
            try {
                android.graphics.Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),
                    (decoder,info,src)->{
                        int size=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
                        decoder.setTargetSampleSize(Math.max(1,(size+2047)/2048));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    });
                runOnUiThread(()->{if(!isDestroyed()){photo.setImageBitmap(bitmap);edit.setEnabled(true);}});
            } catch(Exception e){runOnUiThread(()->edit.setText(R.string.open_failed));}
        }).start();
    }
}
