package com.nexvary.smartcleaner;
import android.app.*;import android.content.*;import android.graphics.*;import android.net.*;import android.widget.*;import java.io.*;import org.junit.*;import static org.junit.Assert.*;
public class BaselineTest extends ScreenTest {
 @Test public void baseline()throws Exception{
 assertFalse(PasscodeStore.configured(ctx));
 SharedPreferences p=ctx.getSharedPreferences("file_hub",0);
 for(String lang:new String[]{"ar","en"}){
 p.edit().putString("ui_language",lang).commit();
 Activity a=open(AllInOneHubActivity.class);
 test.runOnMainSync(()->((EditText)a.findViewById(R.id.toolSearch)).setText("PDF"));capture(a);test.runOnMainSync(a::finish);
 File png=new File(ctx.getFilesDir(),"sample.png");
 try(OutputStream out=new FileOutputStream(png)){BitmapFactory.decodeResource(ctx.getResources(),R.drawable.ic_images_emerald).compress(Bitmap.CompressFormat.PNG,100,out);}
 Activity b=test.startActivitySync(new Intent(ctx,ImageToolsActivity.class).setData(Uri.fromFile(png)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 capture(b);test.runOnMainSync(b::finish);
 }
 File v=new File(ctx.getFilesDir(),"vault");v.mkdirs();
 VaultCrypto.store().save(new ByteArrayInputStream(new byte[]{1,5,5}),new File(v,"upgrade155.nxv"),"قبل.pdf","application/pdf");
 p.edit().putString("ui_language","ar").putBoolean("frequency",true).commit();
 if(FileHubStore.fav(ctx).isEmpty())FileHubStore.toggleFav(ctx,"content://example/test","before.pdf");
 }
}
