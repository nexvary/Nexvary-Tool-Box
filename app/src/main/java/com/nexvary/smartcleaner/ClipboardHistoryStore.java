package com.nexvary.smartcleaner;
import android.content.*;import java.util.*;
public final class ClipboardHistoryStore{
 private static final String P="clipboard_history";
 public static void add(Context c,String s){s=s==null?"":s.trim();if(s.isEmpty())return;String old=c.getSharedPreferences(P,0).getString("items","");LinkedHashSet<String>x=new LinkedHashSet<>();x.add(s);for(String q:old.split("\u241E"))if(!q.isEmpty())x.add(q);ArrayList<String>a=new ArrayList<>(x);if(a.size()>20)a=new ArrayList<>(a.subList(0,20));c.getSharedPreferences(P,0).edit().putString("items",android.text.TextUtils.join("\u241E",a)).apply();}
 public static String get(Context c){return c.getSharedPreferences(P,0).getString("items","");}
 public static void clear(Context c){c.getSharedPreferences(P,0).edit().clear().apply();}
}