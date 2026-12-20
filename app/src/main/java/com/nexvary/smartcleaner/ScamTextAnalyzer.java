package com.nexvary.smartcleaner;
import java.util.*;
import java.util.regex.*;
public final class ScamTextAnalyzer {
 public static class Result { public int score; public final List<String> reasons=new ArrayList<>(); public final List<String> urls=new ArrayList<>(); }
 private static final Pattern URL=Pattern.compile("(?i)\\bhttps?://[^\\s]+|\\b(?:www\\.)?[a-z0-9][a-z0-9.-]+\\.[a-z]{2,}(?:/[^\\s]*)?");
 private static final String[] URGENCY={"urgent","immediately","now","suspended","blocked","آخر تحذير","فوراً","فورا","عاجل","إيقاف","تعليق"};
 private static final String[] SECRETS={"otp","pin","password","cvv","verification code","رمز التحقق","كلمة المرور","الرقم السري","رمز otp"};
 private static final String[] MONEY={"transfer","wallet","bank","instapay","refund","prize","تحويل","محفظة","بنك","انستاباي","جائزة","استرداد"};
 public static Result analyze(String text){
  Result r=new Result(); if(text==null||text.trim().isEmpty()) return r; String low=text.toLowerCase(Locale.ROOT);
  boolean urgency=contains(low,URGENCY), secret=contains(low,SECRETS), money=contains(low,MONEY);
  if(urgency){r.score+=20;r.reasons.add("Urgency or account-pressure language");}
  if(secret){r.score+=35;r.reasons.add("Requests or mentions secret banking/authentication codes");}
  if(money){r.score+=15;r.reasons.add("Financial or transfer-related language");}
  Matcher m=URL.matcher(text); while(m.find()){String u=m.group();r.urls.add(u);LinkRiskAnalyzer.Result lr=LinkRiskAnalyzer.analyze(u);if(lr.score>=30){r.score+=Math.min(35,lr.score/2);r.reasons.add("Suspicious link: "+u);}}
  if((urgency&&secret)||(secret&&money)){r.score+=20;r.reasons.add("High-risk combination of pressure and sensitive financial data");}
  if(low.matches("(?s).*(call|اتصل|واتساب|whatsapp).*\\+?\\d{7,}.*")){r.score+=10;r.reasons.add("Pushes contact through a phone/WhatsApp number");}
  r.score=Math.min(100,r.score); if(r.reasons.isEmpty())r.reasons.add("No strong local scam indicators detected");
  return r;
 }
 private static boolean contains(String s,String[] xs){for(String x:xs)if(s.contains(x))return true;return false;}
}