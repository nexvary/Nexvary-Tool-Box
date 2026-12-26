package com.nexvary.smartcleaner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

public class AboutActivity extends BaseActivity {
    private static final String WEBSITE = "https://nexvary.com/";
    private static final String FACEBOOK = "https://www.facebook.com/share/14p9krEn5ij/";
    private static final String EMAIL = "mailto:info@nexvary.com";
    private static final String YOUTUBE = "https://www.youtube.com/@NexvaryInc";
    private static final String X = "https://x.com/Nexvary";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_about);
        findViewById(R.id.developerSeal).setClipToOutline(true);

        bind(R.id.aboutWebsite, WEBSITE);
        bind(R.id.aboutNetwork, "https://nexvary.net/");
        bind(R.id.aboutFacebook, FACEBOOK);
        bind(R.id.aboutEmail, EMAIL);
        bind(R.id.aboutYouTube, YOUTUBE);
        bind(R.id.aboutX, X);
        android.widget.TextView version = findViewById(R.id.aboutVersion);
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            version.setText(getString(R.string.developer_version, info.versionName, info.getLongVersionCode()));
        } catch (android.content.pm.PackageManager.NameNotFoundException unavailable) {
            version.setVisibility(View.GONE);
        }
    }

    private void bind(int viewId, String uri) {
        View row = findViewById(viewId);
        row.setOnClickListener(v -> openUri(uri));
    }

    private void openUri(String value) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(value));
            startActivity(intent);
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, R.string.no_app_for_link, Toast.LENGTH_LONG).show();
        } catch (Exception error) {
            Toast.makeText(this, R.string.could_not_open_link, Toast.LENGTH_LONG).show();
        }
    }
}
