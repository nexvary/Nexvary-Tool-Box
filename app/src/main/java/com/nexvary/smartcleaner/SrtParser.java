package com.nexvary.smartcleaner;
import java.util.*;import java.util.regex.*;
public final class SrtParser{
 public static class Cue{public long start,end;public String text;}
 private static final Pattern T=Pattern.compile("(\\d\\d):(\\d\\d):(\\d\\d),(\\d\\d\\d)\\s*-->\\s*(\\d\\d):(\\d\\d):(\\d\\d),(\\d\\d\\d)");
 static List<Cue> read(java.io.InputStream in)throws java.io.IOException{
    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
    ArchiveIO.copy(in,bytes,4L<<20);
    String text=java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes.toByteArray())).toString();
    List<Cue> cues=parse(text);
    if(cues.isEmpty()||cues.size()>50000)throw new java.io.IOException();
    cues.sort(Comparator.comparingLong(c->c.start));
    return cues;
 }
 public static List<Cue> parse(String s){List<Cue> out=new ArrayList<>();String[] blocks=s.replace("\r","").split("\n\\s*\n");for(String b:blocks){String[] l=b.split("\n");if(l.length<2)continue;int ti=l[0].contains("-->")?0:1;if(ti>=l.length)continue;Matcher m=T.matcher(l[ti]);if(!m.find())continue;Cue c=new Cue();c.start=ms(m,1);c.end=ms(m,5);if(c.end<=c.start||Integer.parseInt(m.group(2))>59||Integer.parseInt(m.group(3))>59||Integer.parseInt(m.group(6))>59||Integer.parseInt(m.group(7))>59)continue;StringBuilder t=new StringBuilder();for(int i=ti+1;i<l.length;i++){if(t.length()>0)t.append('\n');t.append(l[i].replaceAll("<[^>]+>",""));}c.text=t.toString();if(!c.text.trim().isEmpty())out.add(c);}return out;}
 private static long ms(Matcher m,int i){return Long.parseLong(m.group(i))*3600000L+Long.parseLong(m.group(i+1))*60000L+Long.parseLong(m.group(i+2))*1000L+Long.parseLong(m.group(i+3));}
}