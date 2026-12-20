package com.nexvary.smartcleaner;
import android.app.Activity;
import android.content.*;
import android.content.res.Configuration;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class ToolDirectory {
 static class Entry {
    final int id,label,image;final Class<?> target;
    Entry(int i,int l,int m,Class<?> t){id=i;label=l;image=m;target=t;}
 }
 static final Entry[] all={
    new Entry(R.id.advPasswords,R.string.password_generator,R.drawable.ic_lock_emerald,PasswordGeneratorActivity.class),
    new Entry(R.id.advClipboard,R.string.smart_clipboard,R.drawable.ic_clipboard,SmartClipboardActivity.class),
    new Entry(R.id.advShred,R.string.app_file_shredder,R.drawable.ic_trash,AppFileShredderActivity.class),
    new Entry(R.id.advArchive,R.string.secure_archive,R.drawable.ic_archive,SecureArchiveActivity.class),
    new Entry(R.id.advBatch,R.string.batch_image_compressor,R.drawable.ic_batch_emerald,BatchImageCompressorActivity.class),
    new Entry(R.id.advCompare,R.string.checksum_compare,R.drawable.ic_find,ChecksumCompareActivity.class),
    new Entry(R.id.advMediaInfo,R.string.media_info,R.drawable.ic_info,MediaInfoPickerActivity.class),
    new Entry(R.id.advVideoFrame,R.string.video_frame_extractor,R.drawable.ic_video,VideoFramePickerActivity.class),
    new Entry(R.id.advPdfStamp,R.string.pdf_visual_stamp,R.drawable.ic_watermark_blue,PdfStampPickerActivity.class),
    new Entry(R.id.hubImage,R.string.image_toolbox_hub,R.drawable.ic_images_emerald,ImageToolboxHubActivity.class),
    new Entry(R.id.hubAudio,R.string.audio_toolbox,R.drawable.ic_sound,AudioToolboxActivity.class),
    new Entry(R.id.hubDocuments,R.string.document_lab,R.drawable.ic_docs_gold,DocumentLabActivity.class),
    new Entry(R.id.hubUniversalFiles,R.string.universal_file_hub,R.drawable.ic_metadata_silver,UniversalFileHubActivity.class),
    new Entry(R.id.hubConverter,R.string.universal_converter,R.drawable.ic_convert_blue,UniversalConverterActivity.class),
    new Entry(R.id.hubAdvanced,R.string.advanced_tools,R.drawable.ic_tools_gold,AdvancedToolsActivity.class),
    new Entry(R.id.hubNextGen,R.string.nextgen_tools,R.drawable.ic_next,NextGenToolsActivity.class),
    new Entry(R.id.hubSecurity,R.string.safety_hub,R.drawable.ic_security_emerald,SafetyHubActivity.class),
    new Entry(R.id.hubCleaner,R.string.cleaner_center,R.drawable.ic_clean_green,MainActivity.class),
    new Entry(R.id.hubDuplicates,R.string.duplicate_documents,R.drawable.ic_batch_emerald,DuplicateDocumentFinderActivity.class),
    new Entry(R.id.hubOrganizer,R.string.smart_organizer,R.drawable.ic_organize,FolderOrganizerActivity.class),
    new Entry(R.id.hubAbout,R.string.about_button,R.drawable.ic_about_gold,AboutActivity.class),
    new Entry(R.id.audioExtractTool,R.string.audio_extractor,R.drawable.ic_sound,AudioExtractActivity.class),
    new Entry(R.id.audioInfoTool,R.string.media_info,R.drawable.ic_info,MediaInfoPickerActivity.class),
    new Entry(R.id.audioPlayerTool,R.string.audio_player,R.drawable.ic_sound,AudioPlayerPickerActivity.class),
    new Entry(R.id.audioTrimTool,R.string.audio_trim,R.drawable.ic_sound,AudioTrimPickerActivity.class),
    new Entry(R.id.audioConvertTool,R.string.audio_converter,R.drawable.ic_sound,AudioConvertPickerActivity.class),
    new Entry(R.id.creativeEmergency,R.string.emergency_shield,R.drawable.ic_security_emerald,EmergencyShieldActivity.class),
    new Entry(R.id.creativeAcademy,R.string.scam_academy,R.drawable.ic_books,ScamAcademyActivity.class),
    new Entry(R.id.creativeQr,R.string.qr_shield,R.drawable.ic_qr_purple,QrPayloadAnalyzerActivity.class),
    new Entry(R.id.creativeSession,R.string.safe_session,R.drawable.ic_lock_emerald,SafeSessionActivity.class),
    new Entry(R.id.creativeClipboard,R.string.clipboard_shield,R.drawable.ic_clipboard,ClipboardSafetyActivity.class),
    new Entry(R.id.creativeSnapshot,R.string.security_snapshot,R.drawable.ic_camera,SecuritySnapshotActivity.class),
    new Entry(R.id.labFiles,R.string.universal_file_hub,R.drawable.ic_metadata_silver,UniversalFileHubActivity.class),
    new Entry(R.id.labEpub,R.string.epub_reader,R.drawable.ic_books,EpubPickerActivity.class),
    new Entry(R.id.labPdf,R.string.pdf_tools,R.drawable.ic_pdf_orange,PdfToolsPickerActivity.class),
    new Entry(R.id.labSubtitles,R.string.subtitle_player,R.drawable.ic_video,SubtitleVideoPickerActivity.class),
    new Entry(R.id.labVault,R.string.encrypted_vault,R.drawable.ic_vault_purple,FileVaultActivity.class),
    new Entry(R.id.labDuplicates,R.string.duplicate_documents,R.drawable.ic_batch_emerald,DuplicateDocumentFinderActivity.class),
    new Entry(R.id.labOrganizer,R.string.smart_organizer,R.drawable.ic_organize,FolderOrganizerActivity.class),
    new Entry(R.id.labConverter,R.string.universal_converter,R.drawable.ic_convert_blue,UniversalConverterActivity.class),
    new Entry(R.id.labScanner,R.string.document_scanner,R.drawable.ic_scan_gold,DocumentScannerActivity.class),
    new Entry(R.id.labBackup,R.string.local_backup,R.drawable.ic_backup,LocalBackupActivity.class),
    new Entry(R.id.imgEditor,R.string.image_editor,R.drawable.ic_edit_blue,ImagePickerActivity.class),
    new Entry(R.id.imgPro,R.string.image_pro,R.drawable.ic_palette_gold,ImageProActivity.class),
    new Entry(R.id.imgAdjust,R.string.image_adjust,R.drawable.ic_settings,ImageAdjustActivity.class),
    new Entry(R.id.imgRotateFree,R.string.free_rotate,R.drawable.ic_rotate_blue,FreeRotateActivity.class),
    new Entry(R.id.imgPixelate,R.string.pixelate,R.drawable.ic_mosaic_purple,PixelateActivity.class),
    new Entry(R.id.imgBorderShadow,R.string.border_shadow,R.drawable.ic_border_silver,BorderShadowActivity.class),
    new Entry(R.id.imgBgRemove,R.string.color_bg_remover,R.drawable.ic_bg_emerald,ColorBackgroundRemoverActivity.class),
    new Entry(R.id.imgPalette,R.string.color_palette,R.drawable.ic_palette_gold,ColorPaletteActivity.class),
    new Entry(R.id.imgMeme,R.string.meme_maker,R.drawable.ic_meme_gold,MemeMakerActivity.class),
    new Entry(R.id.imgWatermark,R.string.watermark_tool,R.drawable.ic_watermark_blue,WatermarkActivity.class),
    new Entry(R.id.imgCollage,R.string.collage_maker,R.drawable.ic_collage_purple,CollageActivity.class),
    new Entry(R.id.imgQr,R.string.qr_generator,R.drawable.ic_qr_purple,QrGeneratorActivity.class),
    new Entry(R.id.imgBarcode,R.string.barcode_reader,R.drawable.ic_scan_gold,BarcodeImageReaderActivity.class),
    new Entry(R.id.imgBatch,R.string.batch_image_compressor,R.drawable.ic_batch_emerald,BatchImageCompressorActivity.class),
    new Entry(R.id.imgBatchResize,R.string.batch_resize,R.drawable.ic_resize_emerald,BatchResizeActivity.class),
    new Entry(R.id.imgConverter,R.string.universal_converter,R.drawable.ic_convert_blue,UniversalConverterActivity.class),
    new Entry(R.id.imgToPdf,R.string.image_to_pdf,R.drawable.ic_pdf_orange,ImageToPdfActivity.class),
    new Entry(R.id.imgPdfToImages,R.string.pdf_to_images,R.drawable.ic_images_emerald,PdfToImagesActivity.class),
    new Entry(R.id.imgPdf,R.string.pdf_tools,R.drawable.ic_pdf_orange,PdfToolsPickerActivity.class),
    new Entry(R.id.imgScanner,R.string.document_scanner,R.drawable.ic_scan_gold,DocumentScannerActivity.class),
    new Entry(R.id.imgMetadata,R.string.metadata_editor,R.drawable.ic_metadata_silver,MetadataEditorActivity.class),
    new Entry(R.id.imgHistogram,R.string.histogram,R.drawable.ic_histogram_blue,HistogramActivity.class),
    new Entry(R.id.imgVault,R.string.media_vault,R.drawable.ic_vault_purple,MediaVaultActivity.class),
    new Entry(R.id.nextSign,R.string.digital_signature,R.drawable.ic_signature,DigitalSignatureActivity.class),
    new Entry(R.id.nextDual,R.string.dual_pane_manager,R.drawable.ic_open_file_silver,DualPaneFileManagerActivity.class),
    new Entry(R.id.nextEpubSearch,R.string.epub_search,R.drawable.ic_books,EpubSearchActivity.class),
    new Entry(R.id.nextPdfSearch,R.string.pdf_text_search,R.drawable.ic_zoom,PdfTextSearchActivity.class),
    new Entry(R.id.nextAudioExtract,R.string.audio_extractor,R.drawable.ic_sound,AudioExtractActivity.class),
    new Entry(R.id.nextMetadata,R.string.metadata_editor,R.drawable.ic_metadata_silver,MetadataEditorActivity.class),
    new Entry(R.id.nextQr,R.string.qr_generator,R.drawable.ic_qr_purple,QrGeneratorActivity.class),
    new Entry(R.id.nextBarcode,R.string.barcode_reader,R.drawable.ic_scan_gold,BarcodeImageReaderActivity.class),
    new Entry(R.id.nextMediaVault,R.string.media_vault,R.drawable.ic_vault_purple,MediaVaultActivity.class),
    new Entry(R.id.hubDevice,R.string.device_risk_scan,R.drawable.ic_security_emerald,ScamShieldActivity.class),
    new Entry(R.id.hubLink,R.string.link_shield,R.drawable.ic_web_blue,LinkScannerActivity.class),
    new Entry(R.id.hubMessage,R.string.message_shield,R.drawable.ic_email_gold,ScamMessageActivity.class),
    new Entry(R.id.hubChecklist,R.string.banking_checklist,R.drawable.ic_docs_gold,BankingSafetyActivity.class),
    new Entry(R.id.hubCreative,R.string.creative_protection,R.drawable.ic_next,CreativeProtectionActivity.class)
 };
 static int icon(int id){for(Entry e:all)if(id==e.id)return e.image;return 0;}
 static Context language(Activity a,String code){
    Configuration config=new Configuration(a.getResources().getConfiguration());config.setLocale(new Locale(code));
    return a.createConfigurationContext(config);
 }
 static void launch(Activity a,Class<?> target){
    SharedPreferences p=a.getSharedPreferences("file_hub",0);
    String k="hits."+target.getSimpleName();
    if(p.getBoolean("frequency",false))p.edit().putInt(k,p.getInt(k,0)+1).apply();
    a.startActivity(new Intent(a,target));
 }
 static void install(Activity a){
    SharedPreferences p=a.getSharedPreferences("file_hub",0);
    EditText search=a.findViewById(R.id.toolSearch);CheckBox toggle=a.findViewById(R.id.rememberTools);
    LinearLayout results=a.findViewById(R.id.toolResults);
    LinearLayout quick=a.findViewById(R.id.quickTools);
    Configuration display=a.getResources().getConfiguration();
    boolean wide=display.screenWidthDp>=360&&display.fontScale<=1.15f;
    LinearLayout pair=new LinearLayout(a);
    pair.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
    quick.addView(pair,new LinearLayout.LayoutParams(-1,-2));
    for(int id:new int[]{R.id.hubDocuments,R.id.labVault}){
        for(Entry item:all)if(item.id==id){
            Button tile=new Button(a);tile.setText(item.label);
            tile.setOnClickListener(v->launch(a,item.target));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?0:-1,wide?-1:-2,wide?1:0);
            lp.setMargins(0,0,0,UiPolish.dp(tile,6));if(wide&&id==R.id.hubDocuments)lp.setMarginEnd(UiPolish.dp(tile,12));
            pair.addView(tile,lp);
            tile.setCompoundDrawablesRelativeWithIntrinsicBounds(0,item.image,0,0);
            tile.setGravity(Gravity.CENTER);
        }
    }
    Context ar=language(a,"ar"),en=language(a,"en");
    toggle.setChecked(p.getBoolean("frequency",false));
    Runnable refresh=()->{
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        results.removeAllViews();
        quick.setVisibility(q.isEmpty()?View.VISIBLE:View.GONE);
        if(!q.isEmpty())for(int id:new int[]{R.id.menuMediaBody,R.id.menuPrivacyBody,R.id.menuCompanyBody,R.id.menuStorageBody,R.id.menuDocumentsBody}){
            View body=a.findViewById(id);if(body.getVisibility()==View.VISIBLE){
                ViewGroup container=(ViewGroup)body.getParent();
                container.getChildAt(container.indexOfChild(body)-1).performClick();
            }
        }
        ArrayList<Entry> entries=new ArrayList<>();Set<Class<?>> seen=new HashSet<>();
        for(Entry e:all){
            if(q.isEmpty()){
                if(!toggle.isChecked()||p.getInt("hits."+e.target.getSimpleName(),0)==0)continue;
            }else if(!(ar.getString(e.label)+" "+en.getString(e.label)).toLowerCase(Locale.ROOT).contains(q))continue;
            if(seen.add(e.target))entries.add(e);
        }
        if(q.isEmpty())entries.sort((x,y)->Integer.compare(p.getInt("hits."+y.target.getSimpleName(),0),p.getInt("hits."+x.target.getSimpleName(),0)));
        if((q.isEmpty() && !entries.isEmpty())||(!q.isEmpty() && entries.isEmpty())){
            TextView t=new TextView(a);t.setText(q.isEmpty()?R.string.frequent_tools:R.string.no_tools);results.addView(t);
        }
        Configuration cfg=a.getResources().getConfiguration();
        boolean twoColumns=cfg.screenWidthDp>=500&&cfg.fontScale<=1.3;
        LinearLayout row=null;int count=0;
        for(Entry e:entries){
            if(q.isEmpty()&&count>=4)break;
            if(!twoColumns||count%2==0){row=new LinearLayout(a);results.addView(row,new LinearLayout.LayoutParams(-1,-2));}
            Button b=new Button(a);b.setText(e.label);b.setOnClickListener(v->launch(a,e.target));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(0,0,UiPolish.dp(b,6),UiPolish.dp(b,10));row.addView(b,lp);
            b.setCompoundDrawablesRelativeWithIntrinsicBounds(e.image,0,0,0);count++;
        }
    };
    toggle.setOnCheckedChangeListener((b,on)->{
        SharedPreferences.Editor edit=p.edit().putBoolean("frequency",on);
        if(!on)for(String key:p.getAll().keySet())if(key.startsWith("hits."))edit.remove(key);
        edit.apply();refresh.run();
    });
    search.addTextChangedListener(new TextWatcher(){
        public void afterTextChanged(Editable e){refresh.run();}
        public void beforeTextChanged(CharSequence s,int i,int n,int m){}
        public void onTextChanged(CharSequence s,int i,int n,int m){}
    });
    refresh.run();
 }
}
