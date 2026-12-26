package com.nexvary.smartcleaner;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

public final class FileTypeUtils {
    public static String displayName(Context c, Uri u){
        String n=null;
        if("content".equals(u.getScheme())){
            try(Cursor cur=c.getContentResolver().query(u,null,null,null,null)){
                if(cur!=null && cur.moveToFirst()){
                    int i=cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(i>=0)n=cur.getString(i);
                }
            } catch(Exception ignored){}
        }
        if(n==null){String p=u.getPath(); n=p==null?"file":p.substring(p.lastIndexOf('/')+1);}
        return n;
    }
    public static long size(Context c, Uri u){
        if("content".equals(u.getScheme())){
            try(Cursor cur=c.getContentResolver().query(u,null,null,null,null)){
                if(cur!=null && cur.moveToFirst()){
                    int i=cur.getColumnIndex(OpenableColumns.SIZE); if(i>=0 && !cur.isNull(i)) return cur.getLong(i);
                }
            }catch(Exception ignored){}
        }
        return -1;
    }
    public static String ext(String n){int i=n.lastIndexOf('.'); return i<0?"":n.substring(i+1).toLowerCase(Locale.ROOT);}
    public static String sha256(Context c,Uri u)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256"); byte[] b=new byte[8192]; int r;
        try(InputStream in=c.getContentResolver().openInputStream(u)){while((r=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();md.update(b,0,r);}}
        StringBuilder s=new StringBuilder();for(byte x:md.digest())s.append(String.format(Locale.US,"%02x",x));return s.toString();
    }
    public static byte[] head(Context c,Uri u,int max)throws Exception{
        byte[] out=new byte[max];int n=0,r;try(InputStream in=c.getContentResolver().openInputStream(u)){while(n<max&&(r=in.read(out,n,max-n))>0)n+=r;}
        return Arrays.copyOf(out,n);
    }
    public static String magic(byte[] b){
        if(b.length>=4 && b[0]=='%'&&b[1]=='P'&&b[2]=='D'&&b[3]=='F')return "pdf";
        if(b.length>=4 && b[0]=='P'&&b[1]=='K'&&b[2]==3&&b[3]==4)return "zip";
        if(b.length>=8 && (b[0]&255)==0x89&&b[1]=='P'&&b[2]=='N'&&b[3]=='G')return "png";
        if(b.length>=3 && (b[0]&255)==0xff&&(b[1]&255)==0xd8&&(b[2]&255)==0xff)return "jpg";
        if(b.length>=4 && b[0]=='G'&&b[1]=='I'&&b[2]=='F')return "gif";
        if(b.length>=12 && b[0]=='R'&&b[1]=='I'&&b[2]=='F'&&b[3]=='F'&&b[8]=='W'&&b[9]=='E'&&b[10]=='B'&&b[11]=='P')return "webp";
        return "unknown";
    }
}