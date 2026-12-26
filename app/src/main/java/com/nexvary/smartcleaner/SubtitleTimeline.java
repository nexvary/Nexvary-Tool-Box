package com.nexvary.smartcleaner;

import java.util.*;
import java.util.regex.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Prefix maxima support overlapping cues and backward seeks without a per-frame full scan. */
final class SubtitleTimeline {
    private final List<SrtParser.Cue> cues;
    private final long[] maxEnd;
    SubtitleTimeline(List<SrtParser.Cue> input){
        cues=new ArrayList<>(input);
        cues.sort(Comparator.comparingLong(c->c.start));
        maxEnd=new long[cues.size()];
        long last=-1;
        for(int i=0;i<cues.size();i++) maxEnd[i]=last=Math.max(last,cues.get(i).end);
    }
    String at(long position,long delay){
        long t=position-delay;
        int low=0,high=cues.size();
        while(low<high){
            int mid=(low+high)>>>1;
            if(maxEnd[mid]<t) low=mid+1; else high=mid;
        }
        return low<cues.size() && cues.get(low).start<=t?cues.get(low).text:"";
    }

    private static final Pattern TIME=Pattern.compile("([0-9]{2}):([0-5][0-9]):([0-5][0-9]),([0-9]{3})");
    private static String shift(String text,long delay)throws IOException{
        Matcher m=TIME.matcher(text);
        if(!m.matches())throw new IOException();
        long value=delay;
        int[] weights={3600000,60000,1000,1};
        for(int i=0;i<4;i++)value+=Long.parseLong(m.group(i+1))*weights[i];
        if(value<0||value>=360000000L)throw new IOException();
        return String.format(Locale.ROOT,"%02d:%02d:%02d,%03d",value/3600000,value/60000%60,value/1000%60,value%1000);
    }
    static String retime(String source,long delay)throws IOException{
        if(delay < -3600000 || delay > 3600000)throw new IOException();
        StringBuilder out=new StringBuilder();
        boolean header=true,needText=false;
        int count=0;
        for(int start=0;start<source.length();){
            int newline=source.indexOf('\n',start);
            int end=newline<0?source.length():newline;
            if(end>start&&source.charAt(end-1)=='\r')end--;
            String raw=source.substring(start,end);
            String line=start==0&&raw.startsWith("\ufeff")?raw.substring(1):raw;
            if(line.trim().isEmpty()){
                if(needText)throw new IOException();
                header=true;
            }else if(header){
                if(line.trim().matches("[0-9]+")){
                    if(needText)throw new IOException();
                    needText=true;
                }else{
                    String trimmed=line.trim();
                    if(trimmed.length()<27 || !trimmed.substring(12,trimmed.length()-12).trim().equals("-->"))throw new IOException();
                    String first=shift(trimmed.substring(0,12),delay);
                    String last=shift(trimmed.substring(trimmed.length()-12),delay);
                    if(first.compareTo(last)>=0||++count>50000)throw new IOException();
                    int offset=raw.indexOf(trimmed);
                    raw=raw.substring(0,offset)+first+trimmed.substring(12,trimmed.length()-12)+last+raw.substring(offset+trimmed.length());
                    header=false;
                    needText=true;
                }
            }else {if(line.contains("-->"))throw new IOException();needText=false;}
            int next=newline<0?source.length():newline+1;
            out.append(raw).append(source,end,next);
            start=next;
        }
        if(needText||count==0)throw new IOException();
        return out.toString();
    }

    static File export(InputStream stream,long delay,File directory)throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        ArchiveIO.copy(stream,bytes,4L<<20);
        String source=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes.toByteArray())).toString();
        String shifted=retime(source,delay);
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException();
        File tmp=File.createTempFile("subtitle-",".part",directory);
        try{
            byte[] output=shifted.getBytes(StandardCharsets.UTF_8);
            java.nio.file.Files.write(tmp.toPath(),output);
            if(!Arrays.equals(output,java.nio.file.Files.readAllBytes(tmp.toPath())))throw new IOException();
            try(InputStream check=new FileInputStream(tmp)){
                if(SrtParser.read(check).size()!=SrtParser.parse(source).size())throw new IOException();
            }
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            File target=new File(directory,"subtitles-"+UUID.randomUUID()+".srt");
            java.nio.file.Files.move(tmp.toPath(),target.toPath());
            return target;
        }finally{tmp.delete();}
    }
}
