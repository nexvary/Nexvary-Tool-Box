package com.nexvary.smartcleaner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AllInOneHubActivity extends BaseActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_all_in_one_hub);

        setupAccordion(R.id.menuMediaHeader, R.id.menuMediaBody, R.id.menuMediaArrow);
        setupAccordion(R.id.menuDocumentsHeader, R.id.menuDocumentsBody, R.id.menuDocumentsArrow);
        setupAccordion(R.id.menuPrivacyHeader, R.id.menuPrivacyBody, R.id.menuPrivacyArrow);
        setupAccordion(R.id.menuStorageHeader, R.id.menuStorageBody, R.id.menuStorageArrow);
        setupAccordion(R.id.menuCompanyHeader, R.id.menuCompanyBody, R.id.menuCompanyArrow);

        bind(R.id.hubImage, ImageToolboxHubActivity.class, R.drawable.ic_images_emerald);
        bind(R.id.hubAudio, AudioToolboxActivity.class, R.drawable.ic_audio_gold);

        bind(R.id.hubDocuments, DocumentLabActivity.class, R.drawable.ic_docs_gold);
        bind(R.id.hubUniversalFiles, UniversalFileHubActivity.class, R.drawable.ic_metadata_silver);
        bind(R.id.hubConverter, UniversalConverterActivity.class, R.drawable.ic_convert_blue);

        bind(R.id.hubAdvanced, AdvancedToolsActivity.class, R.drawable.ic_tools_gold);
        bind(R.id.hubNextGen, NextGenToolsActivity.class, R.drawable.ic_next);
        bind(R.id.hubSecurity, SafetyHubActivity.class, R.drawable.ic_security_emerald);

        bind(R.id.hubCleaner, MainActivity.class, R.drawable.ic_clean_green);
        bind(R.id.hubDuplicates, DuplicateDocumentFinderActivity.class, R.drawable.ic_batch_emerald);
        bind(R.id.hubOrganizer, FolderOrganizerActivity.class, R.drawable.ic_organize);
        bind(R.id.hubAbout, AboutActivity.class, R.drawable.ic_about_gold);
        bindExit(R.id.hubExit);
        findViewById(R.id.switchLocale).setOnClickListener(v->{
            getSharedPreferences("file_hub",0).edit().putString("ui_language",UiPolish.arabic(v)?"en":"ar").apply();
            recreate();
        });
        ToolDirectory.install(this);

        // Start with only the first category expanded, like a compact toolbox distribution menu.
        expand(R.id.menuMediaBody, R.id.menuMediaArrow, true);
        expand(R.id.menuDocumentsBody, R.id.menuDocumentsArrow, false);
        expand(R.id.menuPrivacyBody, R.id.menuPrivacyArrow, false);
        expand(R.id.menuStorageBody, R.id.menuStorageArrow, false);
        expand(R.id.menuCompanyBody, R.id.menuCompanyArrow, false);
    }

    private void setupAccordion(int headerId, int bodyId, int arrowId) {
        findViewById(headerId).setOnClickListener(v -> {
            LinearLayout body = findViewById(bodyId);
            boolean show = body.getVisibility() != View.VISIBLE;
            expand(bodyId, arrowId, show);
        });
    }

    private void expand(int bodyId, int arrowId, boolean show) {
        LinearLayout body = findViewById(bodyId);
        TextView arrow = findViewById(arrowId);
        body.setVisibility(show ? View.VISIBLE : View.GONE);
        arrow.setText(show ? "−" : "+");
        arrow.setContentDescription(getString(show ? R.string.collapse_section : R.string.expand_section));
    }

    private void bind(int id, Class<?> target, int icon) {
        Button button = findViewById(id);
        button.setOnClickListener(v -> ToolDirectory.launch(this,target));
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        button.setCompoundDrawablePadding(14);
    }

    private void bindExit(int id) {
        Button button = findViewById(id);
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_exit_red, 0, 0, 0);
        button.setCompoundDrawablePadding(14);
        button.setOnClickListener(v -> {
            SessionGuard.unlocked = false;
            finishAffinity();
        });
    }
}
