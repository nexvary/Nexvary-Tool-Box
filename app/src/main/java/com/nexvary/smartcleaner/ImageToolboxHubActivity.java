package com.nexvary.smartcleaner;
import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;

public class ImageToolboxHubActivity extends BaseActivity {
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  setContentView(R.layout.activity_image_toolbox_hub);

  bind(R.id.imgEditor,ImagePickerActivity.class,R.drawable.ic_edit_blue);
  bind(R.id.imgPro,ImageProActivity.class,R.drawable.ic_edit_blue);
  bind(R.id.imgAdjust,ImageAdjustActivity.class,R.drawable.ic_palette_gold);
  bind(R.id.imgRotateFree,FreeRotateActivity.class,R.drawable.ic_rotate_blue);
  bind(R.id.imgPixelate,PixelateActivity.class,R.drawable.ic_mosaic_purple);
  bind(R.id.imgBorderShadow,BorderShadowActivity.class,R.drawable.ic_border_silver);
  bind(R.id.imgBgRemove,ColorBackgroundRemoverActivity.class,R.drawable.ic_bg_emerald);

  bind(R.id.imgPalette,ColorPaletteActivity.class,R.drawable.ic_palette_gold);
  bind(R.id.imgMeme,MemeMakerActivity.class,R.drawable.ic_meme_gold);
  bind(R.id.imgWatermark,WatermarkActivity.class,R.drawable.ic_watermark_blue);
  bind(R.id.imgCollage,CollageActivity.class,R.drawable.ic_collage_purple);
  bind(R.id.imgQr,QrGeneratorActivity.class,R.drawable.ic_qr_purple);
  bind(R.id.imgBarcode,BarcodeImageReaderActivity.class,R.drawable.ic_qr_purple);

  bind(R.id.imgBatch,BatchImageCompressorActivity.class,R.drawable.ic_batch_emerald);
  bind(R.id.imgBatchResize,BatchResizeActivity.class,R.drawable.ic_resize_emerald);
  bind(R.id.imgConverter,UniversalConverterActivity.class,R.drawable.ic_convert_blue);
  bind(R.id.imgToPdf,ImageToPdfActivity.class,R.drawable.ic_pdf_orange);
  bind(R.id.imgPdfToImages,PdfToImagesActivity.class,R.drawable.ic_pdf_orange);
  bind(R.id.imgPdf,PdfToolsPickerActivity.class,R.drawable.ic_pdf_orange);
  bind(R.id.imgScanner,DocumentScannerActivity.class,R.drawable.ic_scan_gold);
  bind(R.id.imgMetadata,MetadataEditorActivity.class,R.drawable.ic_metadata_silver);
  bind(R.id.imgHistogram,HistogramActivity.class,R.drawable.ic_histogram_blue);
  bind(R.id.imgVault,MediaVaultActivity.class,R.drawable.ic_vault_purple);
 }
 private void bind(int id,Class<?> target,int icon){
  Button button=findViewById(id);
  button.setOnClickListener(v->startActivity(new Intent(this,target)));
  button.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);
  button.setCompoundDrawablePadding(16);
 }
}