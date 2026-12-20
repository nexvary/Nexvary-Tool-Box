package com.nexvary.smartcleaner;

import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class BackupCodec {
 static final int VERSION=0x4e564201, MAX=1048576;
 static byte[] encode(Map<String,?> map,SecretKey key)throws Exception{
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    DataOutputStream d=new DataOutputStream(bytes);
    if(map.isEmpty()||map.size()>256)throw new IOException();
    d.writeInt(map.size());
    for(Map.Entry<String,?> e:map.entrySet()){
        d.writeUTF(e.getKey());Object v=e.getValue();
        if(v instanceof Boolean){d.writeByte(1);d.writeBoolean((Boolean)v);}
        else if(v instanceof Integer){d.writeByte(2);d.writeInt((Integer)v);}
        else if(v instanceof Long){d.writeByte(3);d.writeLong((Long)v);}
        else if(v instanceof Float){d.writeByte(4);d.writeFloat((Float)v);}
        else if(v instanceof String){d.writeByte(5);d.writeUTF((String)v);}
        else if(v instanceof Collection){
            Collection<?> values=(Collection<?>)v;
            if(values.size()>4096)throw new IOException();
            d.writeByte(v instanceof Set?6:7);d.writeInt(values.size());
            for(Object item:values){d.writeUTF((String)item);if(bytes.size()>MAX)throw new IOException();}
        }else throw new IOException();
        if(bytes.size()>MAX-32)throw new IOException();
    }
    Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
    byte[] payload=c.doFinal(bytes.toByteArray());bytes.reset();
    d.writeInt(VERSION);d.write(c.getIV());d.write(payload);return bytes.toByteArray();
 }
 static Map<String,Object> decode(byte[] data,SecretKey key)throws Exception{
    if(data.length>MAX||data.length<32)throw new IOException();
    DataInputStream d=new DataInputStream(new ByteArrayInputStream(data));
    if(d.readInt()!=VERSION)throw new IOException();
    byte[] iv=new byte[12];d.readFully(iv);
    Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv));
    d=new DataInputStream(new ByteArrayInputStream(c.doFinal(data,16,data.length-16)));
    Map<String,Object> result=new LinkedHashMap<>();
    int size=d.readInt();if(size<1||size>256)throw new IOException();
    for(int i=0;i<size;i++){
        String k=d.readUTF();int type=d.readByte();Object value;
        switch(type){
            case 1:value=d.readBoolean();break;
            case 2:value=d.readInt();break;
            case 3:value=d.readLong();break;
            case 4:value=d.readFloat();break;
            case 5:value=d.readUTF();break;
            case 6:case 7:
                int n=d.readInt();if(n<0||n>4096)throw new IOException();
                Collection<String> list=type==6?new HashSet<>():new ArrayList<>();
                for(int j=0;j<n;j++)list.add(d.readUTF());value=list;break;
            default:throw new IOException();
        }
        if(result.put(k,value)!=null)throw new IOException();
    }
    if(d.read()!=-1)throw new IOException();return result;
 }
}
