package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class BaseActivity extends Activity{
 @Override protected void attachBaseContext(android.content.Context base){
    super.attachBaseContext(UiPolish.localized(base));
 }
 private boolean lockGateShown=false;
 @Override protected void onCreate(Bundle b){super.onCreate(b);if(this instanceof FileVaultActivity||this instanceof MediaVaultActivity||this instanceof SecureArchiveActivity||this instanceof PasswordGeneratorActivity||this instanceof SmartClipboardActivity||this instanceof ClipboardSafetyActivity)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
 @Override protected void onResume(){super.onResume();
  if(!SessionGuard.unlocked&&!lockGateShown){
   getWindow().getDecorView().setVisibility(android.view.View.INVISIBLE); lockGateShown=true;
   Intent i=new Intent(this,LockActivity.class);
   i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
   startActivity(i);
  }else if(SessionGuard.unlocked){lockGateShown=false;getWindow().getDecorView().setVisibility(android.view.View.VISIBLE);onAuthorized();}
 }
 @Override protected void onPause(){super.onPause();if(SessionGuard.unlocked)lockGateShown=false;}
 @Override public void setContentView(int layoutResID){super.setContentView(layoutResID);UiPolish.decorate(this);}
 @Override public void onBackPressed(){
  if(isTaskRoot()){
   SessionGuard.unlocked=false;
   finishAffinity();
   return;
  }
  super.onBackPressed();
 }
 protected void persist(android.net.Uri uri,int flags){
    if((flags&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)return;
    if((flags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=0)
        getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
    else getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }
 protected void onAuthorized(){}
 private final java.util.concurrent.ExecutorService jobs=java.util.concurrent.Executors.newSingleThreadExecutor();
 private boolean busy;
 protected void work(TextView status, java.util.concurrent.Callable<String> job){
    if(busy)return;
    status.setOnLongClickListener(null);
    busy=true; status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE); status.setText(R.string.working);
    jobs.execute(()->{
        String result;boolean failed=false;
        try{result=job.call();}catch(VaultFormat.UnsupportedFormat version){failed=true;result=getString(R.string.version158);}
        catch(Exception|OutOfMemoryError ex){failed=true;result=Issue158.report(this,ex);}
        String message=result;boolean diagnostic=failed;
        runOnUiThread(()->{busy=false;if(!isDestroyed()&&message!=null){status.setText(message);if(diagnostic)Issue158.attach(status,message);}});
    });
 }
 @Override protected void onDestroy(){jobs.shutdownNow();super.onDestroy();}
}
