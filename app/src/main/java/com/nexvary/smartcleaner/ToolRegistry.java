package com.nexvary.smartcleaner;

import java.util.Locale;

final class ToolRegistry {
    static final String[] EN = {"Files","Media","Edit","Documents","Protection"};
    static final String[] AR = {"الملفات","الوسائط","التعديل","المستندات","الحماية"};
    static final int[] ICONS = {R.drawable.ic_docs_gold,R.drawable.ic_play,R.drawable.ic_edit_blue,R.drawable.ic_books,R.drawable.ic_security_emerald};

    static class Tool {
        final String id,section,sectionAr,en,ar,keys,mime;
        final int tab,icon;
        final Class<?> target;
        Tool(String id,int tab,String section,String sectionAr,String en,String ar,
             String aliases,int icon,Class<?> target,String mime) {
            this.id=id; this.tab=tab; this.section=section; this.sectionAr=sectionAr;
            this.en=en; this.ar=ar; this.icon=icon; this.target=target; this.mime=mime;
            keys=normalize(id.replace('_',' ')+" "+en+" "+ar+" "+aliases+" "+section+" "+sectionAr);
        }
        String label(boolean arabic){
            if(id.equals("safe_session"))return arabic?"مراجعة مخاطر الاستخدام البنكي":"Banking risk review";
            return arabic?ar:en;
        }
        boolean matches(String query){
            return matchesWords(normalize(query).split(" +"));
        }
        boolean matchesWords(String[] words){
            for(String word:words) if(!keys.contains(word))return false;
            return true;
        }
    }
    private static final java.util.regex.Pattern ALEF=java.util.regex.Pattern.compile("[أإآ]");
    private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("[ً-ْـ]");
    static String normalize(String s){
        return MARKS.matcher(ALEF.matcher(s.toLowerCase(Locale.ROOT)).replaceAll("ا")).replaceAll("").trim();
    }
    static Tool find(String id){
        for(Tool t:ALL) if(t.id.equals(id))return t;
        return null;
    }
    static final Tool[] ALL={
        new Tool("universal_file_hub", 0, "Access", "الوصول", "Open file", "فتح ملف", "files recent favorites حديثة المفضلة", R.drawable.ic_open_file_silver, UniversalFileHubActivity.class, ""),
        new Tool("dual_pane_file_manager", 0, "Access", "الوصول", "File manager", "مدير الملفات", "dual pane لوحتان", R.drawable.ic_organize, DualPaneFileManagerActivity.class, ""),
        new Tool("main", 0, "Access", "الوصول", "Analyze storage", "تحليل المساحة", "cleanup storage space تنظيف تخزين", R.drawable.ic_clean_green, MainActivity.class, ""),
        new Tool("folder_organizer", 0, "Organize", "التنظيم", "Count files by type", "عدد الملفات حسب النوع", "folder مجلد", R.drawable.ic_metadata_silver, FolderOrganizerActivity.class, ""),
        new Tool("duplicate_document_finder", 0, "Organize", "التنظيم", "Duplicate Document Finder", "باحث المستندات المكررة", "duplicate documents", R.drawable.ic_batch_emerald, DuplicateDocumentFinderActivity.class, ""),
        new Tool("zip_manager", 0, "Organize", "التنظيم", "Explore ZIP", "استعراض ZIP", "extract فك ضغط", R.drawable.ic_archive, ZipManagerActivity.class, "application/zip"),
        new Tool("local_backup", 0, "Organize", "التنظيم", "Settings backup", "نسخ الإعدادات", "restore استعادة", R.drawable.ic_backup, LocalBackupActivity.class, ""),
        new Tool("image_preview", 1, "Browse & play", "العرض والتشغيل", "View photos", "عرض الصور", "gallery image معرض", R.drawable.ic_images_emerald, ImagePreviewActivity.class, "image/*"),
        new Tool("video_player", 1, "Browse & play", "العرض والتشغيل", "Play video", "تشغيل فيديو", "movie فيلم", R.drawable.ic_video, VideoPlayerActivity.class, "video/*"),
        new Tool("audio_player", 1, "Browse & play", "العرض والتشغيل", "Play audio", "تشغيل الصوت", "music mp3 موسيقى", R.drawable.ic_audio_gold, AudioPlayerPickerActivity.class, ""),
        new Tool("media_info", 1, "Browse & play", "العرض والتشغيل", "Media Info Center", "مركز معلومات الوسائط", "media info", R.drawable.ic_info, MediaInfoPickerActivity.class, ""),
        new Tool("subtitle_video", 1, "Browse & play", "العرض والتشغيل", "Video + SRT Subtitles", "فيديو + ترجمة SRT", "subtitle player", R.drawable.ic_video, SubtitleVideoPickerActivity.class, ""),
        new Tool("color_palette", 1, "Image analysis", "تحليل الصور", "Color Palette Extractor", "استخراج لوحة الألوان", "color palette", R.drawable.ic_palette_gold, ColorPaletteActivity.class, ""),
        new Tool("histogram", 1, "Image analysis", "تحليل الصور", "Brightness Histogram", "مخطط سطوع الصورة", "histogram", R.drawable.ic_histogram_blue, HistogramActivity.class, ""),
        new Tool("image", 2, "Images", "الصور", "Edit photo", "تعديل صورة", "editor rotate محرر صور تدوير", R.drawable.ic_edit_blue, ImagePickerActivity.class, ""),
        new Tool("image_pro", 2, "Images", "الصور", "Image Pro Editor", "محرر الصور الاحترافي", "image pro", R.drawable.ic_palette_gold, ImageProActivity.class, ""),
        new Tool("image_adjust", 2, "Images", "الصور", "Image Adjustments", "ضبط الصورة", "image adjust", R.drawable.ic_settings, ImageAdjustActivity.class, ""),
        new Tool("free_rotate", 2, "Images", "الصور", "Free Rotate", "تدوير حر", "free rotate", R.drawable.ic_rotate_blue, FreeRotateActivity.class, ""),
        new Tool("pixelate", 2, "Images", "الصور", "Pixelate / Mosaic", "بكسلة / موزاييك", "pixelate", R.drawable.ic_mosaic_purple, PixelateActivity.class, ""),
        new Tool("border_shadow", 2, "Images", "الصور", "Border & Shadow", "إطار وظل", "border shadow", R.drawable.ic_border_silver, BorderShadowActivity.class, ""),
        new Tool("color_background_remover", 2, "Images", "الصور", "Color Background Remover", "إزالة الخلفية باللون", "color bg remover", R.drawable.ic_bg_emerald, ColorBackgroundRemoverActivity.class, ""),
        new Tool("collage", 2, "Images", "الصور", "Collage Maker", "صانع الكولاج", "collage maker", R.drawable.ic_collage_purple, CollageActivity.class, ""),
        new Tool("meme_maker", 2, "Images", "الصور", "Meme Maker", "صانع الميم", "meme maker", R.drawable.ic_meme_gold, MemeMakerActivity.class, ""),
        new Tool("watermark", 2, "Images", "الصور", "Watermark Tool", "أداة العلامة المائية", "watermark tool", R.drawable.ic_watermark_blue, WatermarkActivity.class, ""),
        new Tool("batch_image_compressor", 2, "Images", "الصور", "Batch Image Compressor", "ضاغط الصور الدفعي", "batch image compressor", R.drawable.ic_batch_emerald, BatchImageCompressorActivity.class, ""),
        new Tool("batch_resize", 2, "Images", "الصور", "Batch Resize", "تغيير مقاس دفعي", "batch resize", R.drawable.ic_resize_emerald, BatchResizeActivity.class, ""),
        new Tool("metadata_editor", 2, "Images", "الصور", "JPEG Metadata Editor", "محرر بيانات JPEG الوصفية", "metadata editor", R.drawable.ic_metadata_silver, MetadataEditorActivity.class, ""),
        new Tool("audio_trim", 2, "Audio", "الصوت", "Trim Audio", "قص الصوت", "audio trim", R.drawable.ic_sound, AudioTrimPickerActivity.class, ""),
        new Tool("audio_convert", 2, "Audio", "الصوت", "Repackage as M4A", "تغليف بصيغة M4A", "remux audio تحويل الصوت", R.drawable.ic_convert_blue, AudioConvertPickerActivity.class, ""),
        new Tool("audio_extract", 2, "Video", "الفيديو", "Extract audio from video", "استخراج صوت الفيديو", "video mp3 فصل", R.drawable.ic_sound, AudioExtractActivity.class, ""),
        new Tool("video_frame", 2, "Video", "الفيديو", "Video Frame Extractor", "استخراج لقطة من الفيديو", "video frame extractor", R.drawable.ic_video, VideoFramePickerActivity.class, ""),
        new Tool("pdf_tools", 2, "PDF & conversion", "التحويل و PDF", "Export PDF page", "تصدير صفحة PDF", "split فصل", R.drawable.ic_pdf_orange, PdfToolsPickerActivity.class, ""),
        new Tool("pdf_merge", 2, "PDF & conversion", "التحويل و PDF", "Merge PDFs", "دمج ملفات PDF", "join combine جمع", R.drawable.ic_batch_emerald, PdfToolsActivity.class, "application/pdf"),
        new Tool("pdf_stamp", 2, "PDF & conversion", "التحويل و PDF", "PDF Visual Stamp", "ختم مرئي لملف PDF", "pdf visual stamp", R.drawable.ic_watermark_blue, PdfStampPickerActivity.class, ""),
        new Tool("image_to_pdf", 2, "PDF & conversion", "التحويل و PDF", "Images to PDF", "تحويل الصور إلى PDF", "image to pdf", R.drawable.ic_pdf_orange, ImageToPdfActivity.class, ""),
        new Tool("pdf_to_images", 2, "PDF & conversion", "التحويل و PDF", "PDF to Images", "تحويل PDF إلى صور", "pdf to images", R.drawable.ic_images_emerald, PdfToImagesActivity.class, ""),
        new Tool("universal_converter", 2, "PDF & conversion", "التحويل و PDF", "Universal Converter", "محول الملفات الشامل", "universal converter", R.drawable.ic_convert_blue, UniversalConverterActivity.class, ""),
        new Tool("pdf_reader", 3, "PDF & Office", "المستندات", "Read PDF", "قراءة PDF", "viewer قارئ بي دي اف", R.drawable.ic_pdf_orange, PdfReaderActivity.class, "application/pdf"),
        new Tool("office_reader", 3, "PDF & Office", "المستندات", "Read Office", "قراءة أوفيس", "docx xlsx pptx word excel وورد", R.drawable.ic_docs_gold, OfficeReaderActivity.class, "application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        new Tool("pdf_text_search", 3, "PDF & Office", "المستندات", "PDF Text Search (Lite)", "بحث نص PDF الخفيف", "pdf text search", R.drawable.ic_zoom, PdfTextSearchActivity.class, ""),
        new Tool("epub", 3, "Books & text", "الكتب والنصوص", "EPUB Reader", "قارئ EPUB", "epub reader", R.drawable.ic_books, EpubPickerActivity.class, ""),
        new Tool("text_reader", 3, "Books & text", "الكتب والنصوص", "Read text", "قراءة نص", "txt csv نصوص", R.drawable.ic_metadata_silver, TextReaderActivity.class, "text/*,application/json,application/xml"),
        new Tool("epub_search", 3, "Books & text", "الكتب والنصوص", "EPUB Search", "البحث داخل EPUB", "epub search", R.drawable.ic_books, EpubSearchActivity.class, ""),
        new Tool("document_scanner", 3, "Scan & create", "المسح والإنشاء", "Document Scanner", "ماسح المستندات", "document scanner", R.drawable.ic_scan_gold, DocumentScannerActivity.class, ""),
        new Tool("barcode_image_reader", 3, "Scan & create", "المسح والإنشاء", "QR / Barcode Image Reader", "قارئ QR والباركود من صورة", "barcode reader", R.drawable.ic_scan_gold, BarcodeImageReaderActivity.class, ""),
        new Tool("qr_generator", 3, "Scan & create", "المسح والإنشاء", "Offline QR Generator", "مولد QR دون إنترنت", "qr generator", R.drawable.ic_qr_purple, QrGeneratorActivity.class, ""),
        new Tool("file_vault", 4, "Private storage", "الخزائن", "File vault", "خزنة الملفات", "encrypt safe lock تشفير الخزنة", R.drawable.ic_vault_purple, FileVaultActivity.class, ""),
        new Tool("media_vault", 4, "Private storage", "الخزائن", "Encrypted Media Vault", "خزنة الوسائط المشفرة", "media vault", R.drawable.ic_vault_purple, MediaVaultActivity.class, ""),
        new Tool("secure_archive", 4, "Private storage", "الخزائن", "Encrypted Secure Archive", "أرشيف مشفر آمن", "secure archive", R.drawable.ic_archive, SecureArchiveActivity.class, ""),
        new Tool("app_file_shredder", 4, "Private storage", "الخزائن", "App File Shredder", "حذف ملفات التطبيق", "app file shredder", R.drawable.ic_trash, AppFileShredderActivity.class, ""),
        new Tool("safe_open", 4, "File safety", "سلامة الملفات", "Inspect before opening", "فحص قبل الفتح", "safe أمان", R.drawable.ic_security_emerald, SafeOpenActivity.class, "*/*"),
        new Tool("file_integrity", 4, "File safety", "سلامة الملفات", "File integrity", "سلامة الملف", "sha256 hash بصمة", R.drawable.ic_signature, FileIntegrityActivity.class, "*/*"),
        new Tool("secure_share", 4, "File safety", "سلامة الملفات", "Secure sharing", "مشاركة آمنة", "send إرسال", R.drawable.ic_network, SecureShareActivity.class, "*/*"),
        new Tool("checksum_compare", 4, "File safety", "سلامة الملفات", "Checksum Compare", "مقارنة البصمة", "checksum compare", R.drawable.ic_find, ChecksumCompareActivity.class, ""),
        new Tool("digital_signature", 4, "File safety", "سلامة الملفات", "Digital File Signature", "توقيع رقمي للملفات", "digital signature", R.drawable.ic_signature, DigitalSignatureActivity.class, ""),
        new Tool("virus_scan", 4, "Device", "الجهاز", "Review APK risks", "تقييم مخاطر APK", "virus فحص تطبيق", R.drawable.ic_find, VirusScanActivity.class, ""),
        new Tool("apps_analyzer", 4, "Device", "الجهاز", "Analyze apps", "تحليل التطبيقات", "apps برامج", R.drawable.ic_cards, AppsAnalyzerActivity.class, ""),
        new Tool("security_center", 4, "Device", "الجهاز", "Security center", "مركز الحماية", "device جهاز", R.drawable.ic_security_emerald, SecurityCenterActivity.class, ""),
        new Tool("security_snapshot", 4, "Device", "الجهاز", "Security Snapshot", "لقطة حالة الأمان", "security snapshot", R.drawable.ic_camera, SecuritySnapshotActivity.class, ""),
        new Tool("scam_shield", 4, "Fraud prevention", "مكافحة الاحتيال", "DEVICE SCAM-RISK SCAN", "فحص مخاطر الاحتيال بالجهاز", "device risk scan", R.drawable.ic_security_emerald, ScamShieldActivity.class, ""),
        new Tool("link_scanner", 4, "Fraud prevention", "مكافحة الاحتيال", "LINK SHIELD", "درع الروابط", "link shield", R.drawable.ic_web_blue, LinkScannerActivity.class, ""),
        new Tool("scam_message", 4, "Fraud prevention", "مكافحة الاحتيال", "Scam Message Analyzer", "محلل رسائل الاحتيال", "message shield", R.drawable.ic_email_gold, ScamMessageActivity.class, ""),
        new Tool("qr_payload_analyzer", 4, "Fraud prevention", "مكافحة الاحتيال", "QR Link Shield", "درع روابط QR", "qr shield", R.drawable.ic_qr_purple, QrPayloadAnalyzerActivity.class, ""),
        new Tool("scam_academy", 4, "Fraud prevention", "مكافحة الاحتيال", "Scam Pattern Academy", "أكاديمية أنماط الاحتيال", "scam academy", R.drawable.ic_books, ScamAcademyActivity.class, ""),
        new Tool("safety_hub", 4, "Fraud prevention", "مكافحة الاحتيال", "Safety report", "تقرير السلامة", "share مشاركة", R.drawable.ic_docs_gold, SafetyHubActivity.class, ""),
        new Tool("emergency_shield", 4, "Privacy", "الخصوصية", "Emergency Scam Shield", "درع طوارئ الاحتيال", "emergency shield", R.drawable.ic_security_emerald, EmergencyShieldActivity.class, ""),
        new Tool("banking_safety", 4, "Privacy", "الخصوصية", "Banking Safety Checklist", "قائمة أمان الخدمات البنكية", "banking checklist", R.drawable.ic_docs_gold, BankingSafetyActivity.class, ""),
        new Tool("safe_session", 4, "Privacy", "الخصوصية", "Safe Banking Session", "جلسة بنكية آمنة", "safe session banking risk review مراجعة مخاطر الاستخدام البنكي", R.drawable.ic_lock_emerald, SafeSessionActivity.class, ""),
        new Tool("password_generator", 4, "Privacy", "الخصوصية", "Password Generator", "مولد كلمات المرور", "password generator", R.drawable.ic_lock_emerald, PasswordGeneratorActivity.class, ""),
        new Tool("smart_clipboard", 4, "Privacy", "الخصوصية", "Smart Clipboard", "الحافظة الذكية", "smart clipboard", R.drawable.ic_clipboard, SmartClipboardActivity.class, ""),
        new Tool("clipboard_safety", 4, "Privacy", "الخصوصية", "Clipboard Safety Check", "فحص أمان الحافظة", "clipboard shield", R.drawable.ic_clipboard, ClipboardSafetyActivity.class, "")
    };
}
