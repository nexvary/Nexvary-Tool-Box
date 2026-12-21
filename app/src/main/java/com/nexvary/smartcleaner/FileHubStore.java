package com.nexvary.smartcleaner;
import android.content.*;
import java.util.*;
public final class FileHubStore{
 private static final String P="file_hub";
 public static void recent(Context c,String uri,String name){
   LinkedHashSet<String>s=new LinkedHashSet<>();s.add(uri+"|"+name);
   String old=c.getSharedPreferences(P,0).getString("recent","");
   for(String x:old.split("\n"))if(!x.isEmpty()&&!x.startsWith(uri+"|"))s.add(x);
   ArrayList<String>a=new ArrayList<>(s);if(a.size()>20)a=new ArrayList<>(a.subList(0,20));
   c.getSharedPreferences(P,0).edit().putString("recent",android.text.TextUtils.join("\n",a)).apply();
 }
 public static String recent(Context c){return c.getSharedPreferences(P,0).getString("recent","");}
 public static void toggleFav(Context c,String uri,String name){
   Set<String>s=new HashSet<>(c.getSharedPreferences(P,0).getStringSet("fav",new HashSet<>()));String v=uri+"|"+name;
   if(s.contains(v))s.remove(v);else s.add(v);
   c.getSharedPreferences(P,0).edit().putStringSet("fav",s).apply();
 }
 public static Set<String> fav(Context c){return new HashSet<>(c.getSharedPreferences(P,0).getStringSet("fav",new HashSet<>()));}
}