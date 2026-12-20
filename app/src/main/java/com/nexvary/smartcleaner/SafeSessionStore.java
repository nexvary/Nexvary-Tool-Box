package com.nexvary.smartcleaner;
import android.content.*;
public final class SafeSessionStore{
 static final String P="safe_session";
 public static void set(Context c,boolean on){c.getSharedPreferences(P,0).edit().putBoolean("on",on).putLong("at",System.currentTimeMillis()).apply();}
 public static boolean on(Context c){return c.getSharedPreferences(P,0).getBoolean("on",false);}
 public static long at(Context c){return c.getSharedPreferences(P,0).getLong("at",0);}
}