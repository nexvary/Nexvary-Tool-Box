package com.nexvary.smartcleaner;

import java.io.*;
import java.security.SecureRandom;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Versioned settings-only envelope. No phone keys, URIs, sessions or file contents. */
final class PortableSettings {
    static final int MAX=BackupCodec.MAX+20;
    private static final int MAGIC=0x4e565001;
    static final String PINS="dashboard.tools";
    private static SecretKeySpec key(char[] password,byte[] salt)throws Exception{
        if(password.length<12||password.length>256)throw new IOException();
        PBEKeySpec spec=new PBEKeySpec(password,salt,600000,256);
        try{
            byte[] material=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            try{return new SecretKeySpec(material,"AES");}
            finally{Arrays.fill(material,(byte)0);}
        }finally{spec.clearPassword();}
    }
    static void validate(Map<String,?> values)throws IOException{
        if(values.isEmpty()||values.containsKey("appearance")!=values.containsKey("ui_language"))throw new IOException();
        for(String name:values.keySet()){
            Object v=values.get(name);
            if("ui_language".equals(name)&&Arrays.asList("","en","ar").contains(v))continue;
            if("appearance".equals(name)&&v instanceof Integer&&(Integer)v>=0&&(Integer)v<=3)continue;
            if(PINS.equals(name)&&v instanceof Set && ((Set<?>)v).size()<=128){
                for(Object id:(Set<?>)v)if(!(id instanceof String)||!((String)id).matches("[a-z0-9_]{1,64}"))throw new IOException();
                continue;
            }
            throw new IOException();
        }
    }
    static byte[] encode(Map<String,?> values,char[] password)throws Exception{
        validate(values);
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        out.writeInt(MAGIC);
        out.write(salt);
        out.write(BackupCodec.encode(values,key(password,salt)));
        return bytes.toByteArray();
    }
    static Map<String,Object> decode(byte[] data,char[] password)throws Exception{
        if(data.length<52||data.length>MAX||new DataInputStream(new ByteArrayInputStream(data)).readInt()!=MAGIC)throw new IOException();
        Map<String,Object> result=BackupCodec.decode(Arrays.copyOfRange(data,20,data.length),key(password,Arrays.copyOfRange(data,4,20)));
        validate(result);
        return result;
    }
}
