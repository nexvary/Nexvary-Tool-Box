package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;
public class HistogramActivity extends BaseActivity{
 static final int PICK=12010;ImageView image;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_histogram);image=findViewById(R.id.histogramImage);findViewById(R.id.histogramPick).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 private final ImageAnalysis159 analysis=new ImageAnalysis159();
 @Override protected void onDestroy(){analysis.close();super.onDestroy();}
 @Override protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);
    if(r!=PICK||c!=RESULT_OK||d==null||d.getData()==null)return;
    image.setImageDrawable(null);
    analysis.load(this,d.getData(),findViewById(R.id.histogramStatus),this::draw,image::setImageBitmap);
 }
 Bitmap draw(Bitmap b){int[]h=new int[256];int sx=Math.max(1,b.getWidth()/500),sy=Math.max(1,b.getHeight()/500),max=1;for(int y=0;y<b.getHeight();y+=sy)for(int x=0;x<b.getWidth();x+=sx){int c=b.getPixel(x,y);int v=(Color.red(c)+Color.green(c)+Color.blue(c))/3;h[v]++;max=Math.max(max,h[v]);}Bitmap o=Bitmap.createBitmap(768,360,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(o);c.drawColor(Color.BLACK);Paint p=new Paint();p.setColor(Color.WHITE);p.setStrokeWidth(3);for(int i=0;i<256;i++){float x=i*3f,hh=320f*h[i]/max;c.drawLine(x,340,x,340-hh,p);}return o;}
}