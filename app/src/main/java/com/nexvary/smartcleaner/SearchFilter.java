package com.nexvary.smartcleaner;

import java.util.Locale;
import java.util.regex.Pattern;

/** AND across populated fields. Unknown file attributes cannot satisfy numeric constraints. */
final class SearchFilter {
    private static final Pattern MARKS=Pattern.compile("[ً-ْـ]");
    private static final Pattern ALEF=Pattern.compile("[أإآ]");
    private final String name,extension,type,location;
    private final long min,max,since;
    SearchFilter(String[] fields,long nowSeconds) {
        name=normalize(fields[0]);
        extension=fields[1].trim().toLowerCase(Locale.ROOT);
        type=normalize(fields[2]);
        location=normalize(fields[3]);
        min=number(fields[4]);
        max=number(fields[5]);
        long days=number(fields[6]);
        if(max>=0 && min>max || days>365000 || days==0) throw new IllegalArgumentException();
        since=days<0?-1:Math.max(1,nowSeconds-days*86400);
    }
    private static long number(String s){
        if(s.trim().isEmpty()) return -1;
        long n=Long.parseLong(s.trim());
        if(n<0) throw new IllegalArgumentException();
        return n;
    }
    private static String normalize(String value){
        return MARKS.matcher(ALEF.matcher(value.toLowerCase(Locale.ROOT)).replaceAll("ا")).replaceAll("").trim();
    }
    boolean matches(MediaItem item) {
        if(min>=0 && item.size<min || max>=0 && (item.size<0 || item.size>max)
                || since>=0 && item.modified<since) return false;
        if(!extension.isEmpty() && !item.name.toLowerCase(Locale.ROOT)
                .endsWith(extension.startsWith(".")?extension:"."+extension)) return false;
        if(!name.isEmpty() && !normalize(item.name).contains(name)) return false;
        if(!type.isEmpty() && !normalize(item.mime).contains(type)) return false;
        return location.isEmpty() || normalize(item.volume+" "+item.relativePath).contains(location);
    }
}
