package com.nexvary.smartcleaner;
import android.content.*;
public final class TrustedContactStore{
 private static final String P="trusted_contact";
 public static void save(Context c,String name,String phone){c.getSharedPreferences(P,0).edit().putString("name",name).putString("phone",phone).apply();}
 public static String name(Context c){return c.getSharedPreferences(P,0).getString("name","");}
 public static String phone(Context c){return c.getSharedPreferences(P,0).getString("phone","");}
}