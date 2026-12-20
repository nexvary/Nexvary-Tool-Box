package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.widget.*;
public class EmergencyShieldActivity extends BaseActivity{
 EditText name,phone; TextView guide;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_emergency_shield);name=findViewById(R.id.trustedName);phone=findViewById(R.id.trustedPhone);guide=findViewById(R.id.emergencyGuide);name.setText(TrustedContactStore.name(this));phone.setText(TrustedContactStore.phone(this));
 findViewById(R.id.saveTrusted).setOnClickListener(v->{TrustedContactStore.save(this,name.getText().toString(),phone.getText().toString());Toast.makeText(this,R.string.saved_local,Toast.LENGTH_SHORT).show();});
 findViewById(R.id.callTrusted).setOnClickListener(v->{String p=TrustedContactStore.phone(this);if(!p.isEmpty())startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+Uri.encode(p))));});
 findViewById(R.id.emergencyMode).setOnClickListener(v->guide.setText(R.string.emergency_steps));}}
