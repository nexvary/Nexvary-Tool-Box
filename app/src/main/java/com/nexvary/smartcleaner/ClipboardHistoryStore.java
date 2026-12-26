package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;

public final class ClipboardHistoryStore {
    private static final String PREF="clipboard_history", KEY="NEXVARY_CLIPBOARD_159";
    private static final String SEP="\u241E";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,0);}

    private static void write(SharedPreferences p,String value) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,VaultCrypto.key(KEY));
        String data=Base64.encodeToString(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
        if(!p.edit().putString("sealed",data)
                .putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP))
                .remove("items").commit())throw new java.io.IOException();
    }

    private static String read(SharedPreferences p) throws Exception {
        if(!p.contains("sealed")){
            String old=p.getString("items","");
            if(!old.isEmpty())write(p,old);
            return old;
        }
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        byte[] iv=Base64.decode(p.getString("iv",""),Base64.NO_WRAP);
        cipher.init(Cipher.DECRYPT_MODE,VaultCrypto.existing(KEY),new GCMParameterSpec(128,iv));
        return new String(cipher.doFinal(Base64.decode(p.getString("sealed",""),Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }

    public static synchronized void add(Context c,String s){
        if(s==null||s.trim().isEmpty()||s.contains(SEP)||s.length()>8192)return;
        try{
            SharedPreferences p=prefs(c);
            LinkedHashSet<String> entries=new LinkedHashSet<>();
            entries.add(s.trim());
            for(String item:read(p).split(SEP)){
                if(entries.size()>=20)break;
                if(!item.isEmpty())entries.add(item);
            }
            write(p,String.join(SEP,entries));
        }catch(Exception error){unavailable(c);}
    }
    public static synchronized String get(Context c){
        try{return read(prefs(c));}
        catch(Exception error){unavailable(c);return "";}
    }
    private static void unavailable(Context c){
        new android.os.Handler(android.os.Looper.getMainLooper()).post(()->
            android.widget.Toast.makeText(c,R.string.open_failed,android.widget.Toast.LENGTH_SHORT).show());
    }
    public static synchronized void clear(Context c){prefs(c).edit().clear().apply();}
}
