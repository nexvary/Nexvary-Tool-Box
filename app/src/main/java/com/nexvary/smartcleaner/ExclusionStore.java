package com.nexvary.smartcleaner;
import android.content.Context;import java.util.HashSet;import java.util.Set;
public final class ExclusionStore{
 private static final String PREF="nexvary_exclusions", KEY="uris"; private ExclusionStore(){}
 public static boolean isExcluded(Context c, MediaItem i){return c.getSharedPreferences(PREF,0).getStringSet(KEY,new HashSet<>()).contains(i.uri.toString());}
 public static void toggle(Context c, MediaItem i){Set<String>s=new HashSet<>(c.getSharedPreferences(PREF,0).getStringSet(KEY,new HashSet<>()));String u=i.uri.toString();if(!s.add(u))s.remove(u);c.getSharedPreferences(PREF,0).edit().putStringSet(KEY,s).apply();}
}