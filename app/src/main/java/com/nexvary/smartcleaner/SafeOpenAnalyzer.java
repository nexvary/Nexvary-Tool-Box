package com.nexvary.smartcleaner;
import android.content.*;import android.net.*;import java.util.*;
public final class SafeOpenAnalyzer{
 public static class Result{public int score;public final List<String> reasons=new ArrayList<>();public String ext,magic,name;}
 public static Result analyze(Context c,Uri u)throws Exception{
  Result r=new Result();r.name=FileTypeUtils.displayName(c,u);r.ext=FileTypeUtils.ext(r.name);r.magic=FileTypeUtils.magic(FileTypeUtils.head(c,u,64));
  String low=r.name.toLowerCase(Locale.ROOT);
  if(low.matches(".*\\.(jpg|png|pdf|docx|xlsx|pptx|txt)\\.(apk|exe|js|bat|cmd)$")){r.score+=60;r.reasons.add("Double extension can disguise executable content");}
  if(Arrays.asList("apk","exe","js","bat","cmd","scr").contains(r.ext)){r.score+=35;r.reasons.add("Executable or script-like file type");}
  if(r.magic.equals("zip")&&!Arrays.asList("zip","docx","xlsx","pptx","apk").contains(r.ext)){r.score+=30;r.reasons.add("File signature looks like ZIP but extension differs");}
  if(r.magic.equals("pdf")&&!r.ext.equals("pdf")){r.score+=25;r.reasons.add("PDF signature does not match extension");}
  long size=FileTypeUtils.size(c,u);if(size==0){r.score+=10;r.reasons.add("Empty file");}
  r.score=Math.min(100,r.score);if(r.reasons.isEmpty())r.reasons.add("No obvious local file-risk indicators");
  return r;
 }}
