package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.widget.*;
public class PasswordGeneratorActivity extends BaseActivity{
 TextView out;SeekBar len;CheckBox symbols;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_password_generator);out=findViewById(R.id.passwordOutput);len=findViewById(R.id.passwordLength);symbols=findViewById(R.id.passwordSymbols);
 findViewById(R.id.generatePassword).setOnClickListener(v->go());findViewById(R.id.copyPassword).setOnClickListener(v->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData clip=ClipData.newPlainText("NEXVARY",out.getText());
 android.os.PersistableBundle flags=new android.os.PersistableBundle();
 flags.putBoolean("android.content.extra.IS_SENSITIVE",true);
 clip.getDescription().setExtras(flags);
 cm.setPrimaryClip(clip);Toast.makeText(this,R.string.copied,Toast.LENGTH_SHORT).show();});go();}
 void go(){out.setText(PasswordGenerator.generate(12+len.getProgress(),symbols.isChecked()));}
}