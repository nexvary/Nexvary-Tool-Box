package com.nexvary.smartcleaner;

import android.net.Uri;
import java.net.IDN;
import java.util.*;
import java.util.regex.Pattern;

public final class LinkRiskAnalyzer {
    public static class Result {
        public int score; public String host; public final List<String> reasons=new ArrayList<>();
        public boolean officialBankDomain;
    }
    private static final Pattern IPV4=Pattern.compile("^(?:\\d{1,3}\\.){3}\\d{1,3}$");
    private static final Set<String> SHORTENERS=new HashSet<>(Arrays.asList("bit.ly","tinyurl.com","t.co","cutt.ly","is.gd","rb.gy","shorturl.at"));

    public static Result analyze(String raw){
        Result r=new Result();
        if(raw==null) return r;
        String text=raw.trim();
        if(!text.matches("(?i)^https?://.*")) text="https://"+text;
        try {
            Uri u=Uri.parse(text);
            String h=u.getHost();
            if(h==null){ r.score=80; r.reasons.add("Invalid or hidden host"); return r; }
            h=h.toLowerCase(Locale.ROOT); r.host=h;
            if(h.startsWith("www.")) h=h.substring(4);
            String unicode=IDN.toUnicode(h);
            if(h.contains("xn--")){ r.score+=35; r.reasons.add("Punycode / look-alike domain"); }
            if(!unicode.equals(h) && unicode.chars().anyMatch(c->c>127)){ r.score+=20; r.reasons.add("Internationalized hostname"); }
            if(IPV4.matcher(h).matches()){ r.score+=40; r.reasons.add("Uses IP address instead of domain"); }
            if(SHORTENERS.contains(h)){ r.score+=25; r.reasons.add("Shortened URL hides final destination"); }
            if(u.getScheme()!=null && u.getScheme().equalsIgnoreCase("http")){ r.score+=15; r.reasons.add("Unencrypted HTTP link"); }
            if(text.contains("@")){ r.score+=20; r.reasons.add("URL contains @ which can disguise destination"); }
            if(h.split("\\.").length>5){ r.score+=10; r.reasons.add("Unusually deep subdomain chain"); }

            for(Map.Entry<String,String> e: OfficialBankDomains.BANKS.entrySet()){
                String official=e.getValue();
                if(h.equals(official) || h.endsWith("."+official)){ r.officialBankDomain=true; r.reasons.add("Matches official domain: "+e.getKey()); break; }
                String brand=e.getKey().toLowerCase(Locale.ROOT).replace(" ","");
                String compact=h.replace("-","").replace(".","");
                String officialCompact=official.replace("-","").replace(".","");
                if(compact.contains(brand.replace("egypt","")) || levenshtein(compact,officialCompact)<=3){
                    r.score+=35; r.reasons.add("Looks similar to official bank domain: "+e.getKey());
                }
            }
            String low=text.toLowerCase(Locale.ROOT);
            if(low.matches(".*(otp|pin|verify|urgent|suspend|update|prize|wallet|instapay|bank|account).*")) { r.score+=10; r.reasons.add("Contains financial/urgent lure terms"); }
            r.score=Math.min(100,r.score);
            if(r.reasons.isEmpty()) r.reasons.add("No obvious local phishing indicators found");
        } catch(Exception ex){ r.score=80; r.reasons.add("Unable to safely parse URL"); }
        return r;
    }
    private static int levenshtein(String a,String b){
        int[] p=new int[b.length()+1],c=new int[b.length()+1]; for(int j=0;j<=b.length();j++)p[j]=j;
        for(int i=1;i<=a.length();i++){ c[0]=i; for(int j=1;j<=b.length();j++) c[j]=Math.min(Math.min(c[j-1]+1,p[j]+1),p[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1)); int[]t=p;p=c;c=t; }
        return p[b.length()];
    }
}
