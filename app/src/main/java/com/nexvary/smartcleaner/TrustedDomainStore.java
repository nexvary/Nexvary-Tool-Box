package com.nexvary.smartcleaner;
import android.content.*; import java.util.*;
public final class TrustedDomainStore {
 private static final String P="trusted_domains",K="custom";
 public static Set<String> get(Context c){return new HashSet<>(c.getSharedPreferences(P,0).getStringSet(K,new HashSet<>()));}
 public static boolean add(Context c,String raw){
  String d=raw==null?"":raw.trim().toLowerCase(Locale.ROOT).replaceFirst("^https?://","").split("/")[0];
  if(!d.matches("[a-z0-9.-]+\\.[a-z]{2,}"))return false; Set<String>s=get(c);s.add(d);c.getSharedPreferences(P,0).edit().putStringSet(K,s).apply();return true;
 }
 public static boolean matches(Context c,String host){if(host==null)return false;for(String d:get(c))if(host.equals(d)||host.endsWith("."+d))return true;return false;}
}