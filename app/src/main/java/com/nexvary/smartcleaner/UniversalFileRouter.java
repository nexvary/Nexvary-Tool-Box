package com.nexvary.smartcleaner;
import android.app.*;import android.content.*;import android.net.*;import java.util.*;
public final class UniversalFileRouter{
 public static void open(Activity a,Uri u){
  if(u==null)return;String n=FileTypeUtils.displayName(a,u),e=FileTypeUtils.ext(n);Class<?> c=null;
  if(e.equals("pdf"))c=PdfReaderActivity.class;
  else if(e.equals("epub"))c=EpubReaderActivity.class;
  else if(e.equals("docx")||e.equals("xlsx")||e.equals("pptx"))c=OfficeReaderActivity.class;
  else if(Arrays.asList("txt","csv","json","xml","log","md","ini","yaml","yml").contains(e))c=TextReaderActivity.class;
  else if(e.equals("zip"))c=ZipManagerActivity.class;
  else if(Arrays.asList("mp4","mkv","webm","3gp","avi","mov","m4v").contains(e))c=VideoPlayerActivity.class;
  else if(Arrays.asList("mp3","wav","ogg","m4a","aac","flac").contains(e))c=AudioPlayerActivity.class;
  else if(Arrays.asList("jpg","jpeg","png","webp","gif","bmp").contains(e))c=ImagePreviewActivity.class;
  if(c!=null){Intent i=new Intent(a,c);i.setData(u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(i);FileHubStore.recent(a,u.toString(),n);}
  else {Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(u,a.getContentResolver().getType(u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{a.startActivity(i);}catch(Exception ex){android.widget.Toast.makeText(a,R.string.no_viewer,android.widget.Toast.LENGTH_SHORT).show();}}
 }
}