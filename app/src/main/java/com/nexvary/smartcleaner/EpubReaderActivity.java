package com.nexvary.smartcleaner;

import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class EpubReaderActivity extends BaseActivity {
    private TextView title;
    private TextView body;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_office_reader);
        title = findViewById(R.id.officeTitle);
        body = findViewById(R.id.officeBody);

        final Uri uri = getIntent().getData();
        if (uri == null) {
            body.setText(R.string.open_failed);
            return;
        }
        title.setText(FileTypeUtils.displayName(this, uri));
        body.setText(R.string.reading_document);

        executor.execute(new Runnable() {
            @Override public void run() {
                final String result = readEpub(uri);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        body.setText(result);
                    }
                });
            }
        });
    }

    private String readEpub(Uri uri) {
        try {
            String value=DocumentSearch.epub(this,uri);
            return value.isEmpty()?getString(R.string.no_readable_text):value;
        } catch(Exception error){
            return getString(R.string.open_failed);
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
