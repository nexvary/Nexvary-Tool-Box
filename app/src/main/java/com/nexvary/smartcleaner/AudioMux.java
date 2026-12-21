package com.nexvary.smartcleaner;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.io.*;
import java.util.UUID;

final class AudioMux {
 static File save(Context c,Uri uri,long start,long end)throws Exception{
    if(start<0||end<=start)throw new IOException();
    File external=c.getExternalFilesDir(null);
    if(external==null)throw new IOException();
    File dir=new File(external,"Audio Toolbox");
    Files.createDirectories(dir.toPath());
    MediaExtractor ex=new MediaExtractor();
    File tmp=null;
    try{
        tmp=File.createTempFile("mux-", ".part",c.getCacheDir());
        ex.setDataSource(c,uri,null);int index=-1;
        for(int i=0;i<ex.getTrackCount();i++)
            if(MediaFormat.MIMETYPE_AUDIO_AAC.equals(ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME))){index=i;break;}
        if(index<0)throw new IOException("AAC required");
        ex.selectTrack(index);ex.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
        MediaMuxer mux=new MediaMuxer(tmp.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        try{
            int track=mux.addTrack(ex.getTrackFormat(index));mux.start();
            ByteBuffer buf=ByteBuffer.allocateDirect(1<<20);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            long first=-1;
            while(ex.getSampleTime()>=0&&ex.getSampleTime()<end){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                if(ex.getSampleTime()>=start){
                    if((ex.getSampleFlags()&~MediaExtractor.SAMPLE_FLAG_SYNC)!=0||ex.getSampleSize()>buf.capacity())throw new IOException();
                    buf.clear();int n=ex.readSampleData(buf,0);if(n<=0)throw new IOException();
                    if(first<0)first=ex.getSampleTime();
                    info.set(0,n,ex.getSampleTime()-first,(ex.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);
                    mux.writeSampleData(track,buf,info);
                }
                if(!ex.advance())break;
            }
            if(first<0)throw new IOException();mux.stop();
        }finally{mux.release();}
        MediaExtractor verify=new MediaExtractor();
        try{verify.setDataSource(tmp.getPath());verify.selectTrack(0);if(verify.getSampleSize()<=0)throw new IOException();}
        finally{verify.release();}
        File file=new File(dir,UUID.randomUUID()+".m4a");
        File stage=File.createTempFile("mux-", ".part",dir);
        try{
            try(InputStream in=new FileInputStream(tmp);OutputStream out=new FileOutputStream(stage)){
                if(ArchiveIO.copy(in,out,tmp.length())!=tmp.length())throw new IOException();
            }
            if(stage.length()!=tmp.length()||Thread.currentThread().isInterrupted())throw new IOException();
            Files.move(stage.toPath(),file.toPath());
            return file;
        }finally{stage.delete();}
    }finally{ex.release();if(tmp!=null)tmp.delete();}
 }
}
