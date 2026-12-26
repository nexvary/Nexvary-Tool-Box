package com.nexvary.smartcleaner;

import java.io.File;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class Storage161Test {
    @Rule public TemporaryFolder folder=new TemporaryFolder();

    @Test public void sweepPreservesLiveWritesPublishedVaultAndLookalikes() throws Exception {
        File dir=folder.newFolder();
        File live=VaultStages.create(dir);
        File dead=File.createTempFile("vault-161-",".part",dir);
        File unrelated=new File(dir,"vault-personal.part");
        File published=new File(dir,"vault-161-12.nvy");
        for (File f:new File[]{live,dead,unrelated,published}) Files.write(f.toPath(),new byte[]{9});
        File link=new File(dir,"vault-161-123.part");
        Files.createSymbolicLink(link.toPath(),published.toPath());
        VaultStages.sweep(dir,Long.MAX_VALUE);
        assertFalse(dead.exists());
        for(File f:new File[]{live,published,unrelated,link}) assertArrayEquals(new byte[]{9},Files.readAllBytes(f.toPath()));
        VaultStages.release(live);
        assertFalse(live.exists());
    }

    @Test public void pausedWorkerResumesOrCancels() throws Exception {
        for (boolean cancel:new boolean[]{false,true}) {
            ScanControl control=new ScanControl();
            CountDownLatch started=new CountDownLatch(1),finished=new CountDownLatch(1);
            boolean[] stopped={false};
            control.pause(true);
            Thread worker=new Thread(()->{
                control.attach();
                started.countDown();
                stopped[0]=control.stopped();
                control.detach();
                finished.countDown();
            });
            worker.start();
            assertTrue(started.await(2,TimeUnit.SECONDS));
            assertFalse(finished.await(50,TimeUnit.MILLISECONDS));
            if (cancel) control.cancel(); else control.pause(false);
            assertTrue(finished.await(2,TimeUnit.SECONDS));
            assertEquals(cancel,stopped[0]);
        }
    }

    @Test public void phaseEstimatesRequireProgressAndExcludeEarlierSteps() {
        ScanCoverage c=new ScanCoverage();
        c.found=16;
        assertEquals(-1,c.estimateSeconds(3000));
        c.beginPhase(1);
        c.processed=4;
        assertEquals(9,c.estimateSeconds(3000));
        c.beginPhase(2);
        c.phaseStart=3000;
        c.visualTotal=8;
        c.visualDone=4;
        assertEquals(2,c.estimateSeconds(4500));
        c.visualDone=8;
        assertEquals(-1,c.estimateSeconds(4500));
    }
}
