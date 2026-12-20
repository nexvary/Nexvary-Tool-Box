package com.nexvary.smartcleaner;
import android.content.*; import java.text.*; import java.util.*;
public final class ScamHistoryStore {
 private static final String P="scam_history",K="items";
 public static void add(Context c,String type,int score,String detail){
  String safe=(detail==null?"":detail).replace("\n"," ").replace("|","/");
  String line=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault()).format(new Date())+" | "+type+" | "+score+"/100 | "+safe;
  String old=c.getSharedPreferences(P,0).getString(K,""); String n=line+(old.isEmpty()?"":"\n"+old);
  String[] a=n.split("\n"); if(a.length>30)n=android.text.TextUtils.join("\n",Arrays.copyOf(a,30));
  c.getSharedPreferences(P,0).edit().putString(K,n).apply();
 }
 public static String get(Context c){return c.getSharedPreferences(P,0).getString(K,"");}
 public static void clear(Context c){c.getSharedPreferences(P,0).edit().remove(K).apply();}
}