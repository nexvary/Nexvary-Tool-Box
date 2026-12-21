package com.nexvary.smartcleaner;
import java.security.SecureRandom;
public final class PasswordGenerator{
 private static final SecureRandom R=new SecureRandom();
 private static final String U="ABCDEFGHJKLMNPQRSTUVWXYZ",L="abcdefghijkmnopqrstuvwxyz",D="23456789",S="!@#$%^&*_-+=?";
 public static String generate(int len,boolean symbols){
  len=Math.max(12,Math.min(64,len));String chars=U+L+D+(symbols?S:"");StringBuilder b=new StringBuilder();
  b.append(U.charAt(R.nextInt(U.length()))).append(L.charAt(R.nextInt(L.length()))).append(D.charAt(R.nextInt(D.length())));
  if(symbols)b.append(S.charAt(R.nextInt(S.length())));
  while(b.length()<len)b.append(chars.charAt(R.nextInt(chars.length())));
  char[]a=b.toString().toCharArray();for(int i=a.length-1;i>0;i--){int j=R.nextInt(i+1);char t=a[i];a[i]=a[j];a[j]=t;}return new String(a);
 }
}