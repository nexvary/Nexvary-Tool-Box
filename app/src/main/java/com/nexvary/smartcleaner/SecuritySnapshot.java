package com.nexvary.smartcleaner;
import android.content.*;import android.provider.*;import android.text.*;
public final class SecuritySnapshot{
 public static String make(Context c){
  String a=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
  int accessibility=TextUtils.isEmpty(a)?0:a.split(":").length;
  boolean dev=Settings.Global.getInt(c.getContentResolver(),Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,0)==1;
  boolean adb=Settings.Global.getInt(c.getContentResolver(),Settings.Global.ADB_ENABLED,0)==1;
  return "Accessibility services: "+accessibility+"\nDeveloper options: "+(dev?"ON":"OFF")+"\nUSB debugging: "+(adb?"ON":"OFF")+"\nSafe banking session: "+(SafeSessionStore.on(c)?"ON":"OFF");
 }}
