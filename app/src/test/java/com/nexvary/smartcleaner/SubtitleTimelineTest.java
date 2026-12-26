package com.nexvary.smartcleaner;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SubtitleTimelineTest {
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    private static final String SOURCE="\ufeff1\r\n00:00:01,500 --> 00:00:03,000\r\n<i>أهلًا</i> 123\r\n\r\n2\r\n00:00:02,000 --> 00:00:04,000\r\nNext\r\n";
    @Test public void offsetsPreserveFormattingAndRoundTrip()throws Exception{
        String shifted=SubtitleTimeline.retime(SOURCE,59000);
        assertTrue(shifted.contains("00:01:00,500 --> 00:01:02,000"));
        assertEquals(SOURCE,SubtitleTimeline.retime(shifted,-59000));
        File output=SubtitleTimeline.export(new ByteArrayInputStream(SOURCE.getBytes("UTF-8")),59000,folder.newFolder());
        assertEquals(shifted,new String(Files.readAllBytes(output.toPath()),"UTF-8"));
    }
    @Test public void pastZeroAndBrokenRangesFailWithoutOutput()throws Exception{
        File dir=folder.newFolder();
        for(String bad:new String[]{SOURCE,SOURCE.replace("01,500","61,500"),SOURCE+"3\n00:00:07,500 --> 00:00:10,000\nmore"}){
            assertThrows(IOException.class,()->SubtitleTimeline.export(new ByteArrayInputStream(bad.getBytes("UTF-8")),
                    bad.equals(SOURCE)?-1501:0,dir));
        }
        assertEquals(0,dir.list().length);
    }
    @Test public void overlappingCuesPreferFirstAndSeekBackwards(){
        SubtitleTimeline t=new SubtitleTimeline(SrtParser.parse(SOURCE));
        assertEquals("Next",t.at(3500,0));
        assertEquals("أهلًا 123",t.at(3000,0));
        assertEquals("",t.at(1500,200));
        assertEquals("أهلًا 123",t.at(1300,-200));
    }
    @Test public void indexedMatchesLinearForManyOverlaps(){
        List<SrtParser.Cue> cues=new ArrayList<>();
        Random random=new Random(166);
        for(int i=0;i<50000;i++){
            SrtParser.Cue cue=new SrtParser.Cue();
            cue.start=i*20;cue.end=cue.start+random.nextInt(500);cue.text="cue"+i;
            cues.add(cue);
        }
        SubtitleTimeline t=new SubtitleTimeline(cues);
        for(int i=0;i<200;i++){
            long position=random.nextInt(1001000);
            String expected="";
            for(SrtParser.Cue c:cues)if(c.start<=position && c.end>=position){expected=c.text;break;}
            assertEquals(expected,t.at(position,0));
        }
    }
}
