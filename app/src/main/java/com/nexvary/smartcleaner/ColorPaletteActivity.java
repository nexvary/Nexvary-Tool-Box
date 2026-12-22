package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.*;import android.provider.MediaStore;import android.widget.*;import java.util.*;
public class ColorPaletteActivity extends BaseActivity{
 static final int PICK=11002;LinearLayout box;TextView status;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_color_palette);box=findViewById(R.id.paletteBox);status=findViewById(R.id.paletteStatus);findViewById(R.id.palettePick).setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});}
 private final ImageAnalysis159 analysis=new ImageAnalysis159();
 @Override protected void onDestroy(){analysis.close();super.onDestroy();}
 @Override protected void onActivityResult(int r,int c,Intent d){
    super.onActivityResult(r,c,d);
    if(r!=PICK||c!=RESULT_OK||d==null||d.getData()==null)return;
    box.removeAllViews();
    analysis.load(this,d.getData(),status,this::palette,this::display);
 }
 void analyze(Bitmap b){display(palette(b));}
 ArrayList<Map.Entry<Integer,Integer>> palette(Bitmap b){HashMap<Integer,Integer>m=new HashMap<>();int sx=Math.max(1,b.getWidth()/120),sy=Math.max(1,b.getHeight()/120);for(int y=0;y<b.getHeight();y+=sy)for(int x=0;x<b.getWidth();x+=sx){int c=b.getPixel(x,y);int r=Color.red(c)/32*32,g=Color.green(c)/32*32,bl=Color.blue(c)/32*32;int k=Color.rgb(r,g,bl);m.put(k,m.getOrDefault(k,0)+1);}ArrayList<Map.Entry<Integer,Integer>>a=new ArrayList<>(m.entrySet());a.sort((x,y)->Integer.compare(y.getValue(),x.getValue()));return a;}
 void display(ArrayList<Map.Entry<Integer,Integer>> a){box.removeAllViews();for(int i=0;i<Math.min(8,a.size());i++){int c=a.get(i).getKey();TextView t=new TextView(this);String hex=String.format(Locale.US,"#%06X",0xFFFFFF&c);t.setText(hex);t.setTextSize(18);t.setGravity(17);t.setTextColor((Color.red(c)+Color.green(c)+Color.blue(c))<380?Color.WHITE:Color.BLACK);t.setBackgroundColor(c);t.setPadding(10,24,10,24);box.addView(t);}status.setText(R.string.palette_ready);}
}