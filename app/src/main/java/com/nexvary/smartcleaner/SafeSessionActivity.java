package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class SafeSessionActivity extends BaseActivity{
 TextView state;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_safe_session);state=findViewById(R.id.safeSessionState);findViewById(R.id.startSafeSession).setOnClickListener(v->{SafeSessionStore.set(this,true);refresh();});findViewById(R.id.endSafeSession).setOnClickListener(v->{SafeSessionStore.set(this,false);refresh();});findViewById(R.id.safeSessionChecklist).setOnClickListener(v->startActivity(new Intent(this,BankingSafetyActivity.class)));refresh();}
 void refresh(){state.setText(SafeSessionStore.on(this)?R.string.safe_session_on:R.string.safe_session_off);}
}