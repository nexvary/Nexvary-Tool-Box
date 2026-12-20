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
        StringBuilder output = new StringBuilder();
        try {
            InputStream input = getContentResolver().openInputStream(uri);
            if (input == null) return getString(R.string.open_failed);
            try (ZipInputStream zip = new ZipInputStream(input)) {
                ZipEntry entry;
                byte[] buffer = new byte[8192];
                while ((entry = zip.getNextEntry()) != null) {
                    if (entry.isDirectory()) continue;
                    String name = entry.getName().toLowerCase(Locale.ROOT);
                    if (!(name.endsWith(".xhtml") || name.endsWith(".html") || name.endsWith(".htm"))) continue;

                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    int read;
                    while ((read = zip.read(buffer)) > 0) bytes.write(buffer, 0, read);
                    String html = new String(bytes.toByteArray(), "UTF-8");
                    String text = html
                            .replaceAll("(?is)<script.*?</script>", " ")
                            .replaceAll("(?is)<style.*?</style>", " ")
                            .replaceAll("<[^>]+>", " ")
                            .replace("&nbsp;", " ")
                            .replace("&amp;", "&")
                            .replace("&lt;", "<")
                            .replace("&gt;", ">")
                            .replaceAll("[ \\t]+", " ");
                    output.append(text).append("\n\n");
                    if (output.length() > 1_500_000) break;
                }
            }
            if (output.length() == 0) return getString(R.string.no_readable_text);
            return output.toString().trim();
        } catch (Exception error) {
            return getString(R.string.open_failed) + ": " + String.valueOf(error.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
