package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class BaseActivity extends Activity{
 private boolean lockGateShown=false;
 @Override protected void onCreate(Bundle b){super.onCreate(b);}
 @Override protected void onResume(){super.onResume();
  if(PasscodeStore.configured(this)&&!SessionGuard.unlocked&&!lockGateShown){
   lockGateShown=true;
   Intent i=new Intent(this,LockActivity.class);
   i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
   startActivity(i);
  }else if(SessionGuard.unlocked){lockGateShown=false;}
 }
 @Override protected void onPause(){super.onPause();if(SessionGuard.unlocked)lockGateShown=false;}
 @Override public void setContentView(int layoutResID){super.setContentView(layoutResID);UiPolish.decorate(this);}
 @Override public void onBackPressed(){
  if(this instanceof AllInOneHubActivity){
   SessionGuard.unlocked=false;
   finishAffinity();
   return;
  }
  super.onBackPressed();
 }
}