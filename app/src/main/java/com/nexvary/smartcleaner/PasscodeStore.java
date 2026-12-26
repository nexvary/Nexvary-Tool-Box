package com.nexvary.smartcleaner;
import android.content.*;import java.security.*;import java.util.*;import javax.crypto.*;import javax.crypto.spec.*;
public final class PasscodeStore{
 private static final String P="nexvary_lock",SALT="salt",PIN="pin_hash",REC="recovery_hash";
 private PasscodeStore(){}
 public static boolean configured(Context c){return c.getSharedPreferences(P,0).contains(PIN);}
 private static String hex(byte[]b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.US,"%02x",x));return s.toString();}
 private static String hash(String x,String salt)throws Exception{
  byte[] sb=new byte[salt.length()/2];for(int i=0;i<sb.length;i++)sb[i]=(byte)Integer.parseInt(salt.substring(i*2,i*2+2),16);
  PBEKeySpec spec=new PBEKeySpec(x.toCharArray(),sb,120000,256);
  byte[] out=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();return hex(out);
 }
 public static String setup(Context c,String pin)throws Exception{
  byte[]s=new byte[16];new SecureRandom().nextBytes(s);String salt=hex(s);String rec=randomCode();
  c.getSharedPreferences(P,0).edit().putString(SALT,salt).putString(PIN,hash(pin,salt)).putString(REC,hash(rec,salt)).apply();return rec;
 }
 public static boolean verifyPin(Context c,String pin){try{android.content.SharedPreferences p=c.getSharedPreferences(P,0);String s=p.getString(SALT,"");return MessageDigest.isEqual(p.getString(PIN,"").getBytes(),hash(pin,s).getBytes());}catch(Exception e){return false;}}
 public static boolean verifyRecovery(Context c,String code){try{android.content.SharedPreferences p=c.getSharedPreferences(P,0);String s=p.getString(SALT,"");return MessageDigest.isEqual(p.getString(REC,"").getBytes(),hash(code.trim().toUpperCase(Locale.ROOT),s).getBytes());}catch(Exception e){return false;}}
 public static void resetPin(Context c,String pin)throws Exception{android.content.SharedPreferences p=c.getSharedPreferences(P,0);String s=p.getString(SALT,"");p.edit().putString(PIN,hash(pin,s)).apply();}
 private static String randomCode(){final String A="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";SecureRandom r=new SecureRandom();StringBuilder s=new StringBuilder();for(int i=0;i<16;i++){if(i>0&&i%4==0)s.append('-');s.append(A.charAt(r.nextInt(A.length())));}return s.toString();}

 // Separate recovery and PIN budgets. A positive result is the remaining wait.
 static synchronized int checkAttempt(Context c,String value,boolean recovery){
    SharedPreferences p=c.getSharedPreferences("lock_attempts159",0);
    String k=recovery?"recovery":"pin";
    long now=System.currentTimeMillis();
    long wait=p.getLong(k+"_until",0)-now;
    if(wait>300000L){
        wait=300000L;
        p.edit().putLong(k+"_until",now+wait).commit();
    }
    if(wait>0)return (int)((wait+999)/1000);
    boolean valid=recovery?verifyRecovery(c,value):verifyPin(c,value);
    if(valid){
        p.edit().clear().commit();
        return 0;
    }
    int count=Math.min(9,p.getInt(k,0)+1);
    int seconds=count<5?0:Math.min(300,30<<(count-5));
    p.edit().putInt(k,count).putLong(k+"_until",now+seconds*1000L).commit();
    return seconds==0?-1:seconds;
 }
}
