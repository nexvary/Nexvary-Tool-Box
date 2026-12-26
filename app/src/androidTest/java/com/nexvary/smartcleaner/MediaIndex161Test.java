package com.nexvary.smartcleaner;

import android.content.Context;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Collections;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class MediaIndex161Test {
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private static final String DIGEST="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static MediaItem item() {
        MediaItem f=new MediaItem(Uri.parse("content://media/external_primary/images/media/987654"),
                "sample.jpg",42,100,"image/jpeg","Pictures/");
        f.volume="external_primary";
        f.volumeVersion="volume-v1";
        f.generation=12;
        return f;
    }

    @Test public void checkpointSurvivesReopenAndRejectsNewRevision() {
        String db="fixture-"+UUID.randomUUID()+".db";
        MediaItem f=item();
        ScanResult scan=new ScanResult();
        scan.index(f);
        try {
            try(MediaIndex index=new MediaIndex(context,db)) {
                index.start();
                index.checkpoint(context,scan,Collections.singletonMap(f,DIGEST),0,1);
            }
            try(MediaIndex index=new MediaIndex(context,db)) {
                index.start();
                assertEquals(DIGEST,index.lookup(item()));
                f.generation++;
                assertNull(index.lookup(f));
                f.generation--;
                f.volumeVersion="after-reconnect";
                assertNull(index.lookup(f));
                f.volumeVersion="";
                assertNull(index.lookup(f));
                index.complete(true);
                assertNull(index.lookup(item()));
            }
        } finally { context.deleteDatabase(db); }
    }

    @Test public void pickedFilesAreReadOnlyAndRepeatedUriCountsOnce() throws Exception {
        JourneyTest lab=new JourneyTest();
        lab.setup();
        ScanResult old=ScanStore.latest;
        boolean complete=ScanStore.completed;
        long time=ScanStore.completedAt;
        String note=ScanStore.accessNote;
        try {
            Uri uri=lab.sample("index161.png","image/png","test.png");
            String original=FileTypeUtils.sha256(context,uri);
            ScanJob job=new ScanJob(context,"fixture","",java.util.Arrays.asList(uri,uri),true,ScanJob.FULL,6);
            lab.test.runOnMainSync(()->assertTrue(job.start()));
            lab.waitFor("picked file scan",()->ScanJob.current()==null);
            assertSame(job.result,ScanStore.latest);
            assertEquals(1,job.result.all.size());
            CleanupSelection selection=new CleanupSelection(job.result);
            assertFalse(selection.available(job.result.all.get(0)));
            assertFalse(selection.acquire());
            assertEquals(original,FileTypeUtils.sha256(context,uri));
        } finally {
            ScanStore.latest=old;ScanStore.completed=complete;ScanStore.completedAt=time;ScanStore.accessNote=note;
            lab.cleanup();
        }
    }

    @Test public void cancellationLeavesPreviousScanIntact() {
        JourneyTest lab=new JourneyTest();
        ScanResult before=ScanStore.latest;
        ScanJob job=new ScanJob(context,"cancel","",Collections.singletonList(
                Uri.parse("content://example.invalid/no-read")),true,ScanJob.FULL,6);
        job.control.pause(true);
        lab.test.runOnMainSync(()->{
            assertTrue(job.start());
            assertFalse(job.start());
            job.control.cancel();
        });
        lab.waitFor("cancelled scan",()->ScanJob.current()==null);
        assertSame(before,ScanStore.latest);
        assertEquals(0,job.result.all.size());
    }

    @Test public void changedMediaBlocksCleanupAndRecoveryOnlyOffersRescan() {
        ScanResult scan=new ScanResult();
        scan.index(item());
        try (ScanWatch watch=new ScanWatch(context.getContentResolver(),false)) {
            watch.protect(scan);
            assertFalse(scan.readOnly);
            watch.onChange(false);
            watch.protect(scan);
            assertTrue(scan.readOnly);
            assertTrue(scan.mediaChanged);
            assertFalse(new CleanupSelection(scan).acquire());
        }
        try {
            ScanRecovery.begin(context);
            assertTrue(ScanRecovery.pending(context));
        } finally { ScanRecovery.clear(context); }
        assertFalse(ScanRecovery.pending(context));
    }
}
