package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Disposable internal emulator and the test APK's synthetic provider only. */
public class CleanupFlow161Test {
    private final JourneyTest lab = new JourneyTest();
    private final StorageGrantTest grant = new StorageGrantTest();
    private final ContentResolver resolver = lab.c.getContentResolver();
    private final ScanResult previous = ScanStore.latest;
    private final List<Uri> created = new ArrayList<>();
    private final String key = UUID.randomUUID().toString();
    private final byte[] payload = key.getBytes(StandardCharsets.UTF_8);
    private ScanResult scan;
    private MediaItem kept, target;
    private String digest;
    private DetailsActivity screen;
    private AlertDialog confirmation;
    private boolean granted;

    private void write(Uri uri,byte[] data) throws Exception {
        assertTrue(created.contains(uri));
        try (OutputStream stream=resolver.openOutputStream(uri,"wt")) {
            assertNotNull(stream);
            stream.write(data);
        }
    }

    private Set<String> listedIds() {
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(grant.tree,"root");
        Set<String> ids=new HashSet<>();
        try (Cursor c=resolver.query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID},
                null,null,null)) {
            assertNotNull(c);
            while(c.moveToNext()) ids.add(c.getString(0));
        }
        return ids;
    }

    @Before public void prepare() throws Exception {
        lab.setup();
        assertEquals(grant.pkg,lab.c.getPackageName());
        assertEquals(grant.pkg+".test.fixture",grant.tree.getAuthority());
        grant.change("grant");
        granted=true;
        Uri root=DocumentsContract.buildDocumentUriUsingTree(grant.tree,"root");
        for(int n=0;n<2;n++) {
            Uri uri=DocumentsContract.createDocument(resolver,root,"application/octet-stream","verify160-"+key+n);
            assertNotNull(uri);
            created.add(uri);
            write(uri,payload);
        }
        digest=FileTypeUtils.sha256(lab.c,created.get(0));
        scan=new StorageTreeScanner(lab.c).scan(grant.tree,false);
        List<MediaItem> pair=scan.duplicateGroups.get(digest);
        assertNotNull(pair);
        assertEquals(2,pair.size());
        kept=pair.get(0);
        target=pair.get(1);
        assertTrue(created.contains(kept.uri));
        assertTrue(created.contains(target.uri));
        assertNotEquals(kept.uri,target.uri);
        // Never present a file left behind by any other fixture for selection.
        scan.all.retainAll(pair);
        assertEquals(2,scan.all.size());
        ScanStore.latest=scan;
        screen=lab.open(DetailsActivity.class,null);
        lab.waitFor("details",screen::hasWindowFocus);
        lab.test.runOnMainSync(()->{
            assertTrue(screen.findViewById(R.id.selectAllButton).performClick());
            assertFalse(screen.isSelected(kept));
            assertTrue(screen.isSelected(target));
            assertTrue(screen.findViewById(R.id.deleteButton).performClick());
        });
        lab.waitFor("delete dialog",()->!screen.hasWindowFocus());
        // Access only the public dialog buttons, leaving the production listeners intact.
        Field dialog=DetailsActivity.class.getDeclaredField("approval");
        dialog.setAccessible(true);
        confirmation=(AlertDialog)dialog.get(screen);
        assertNotNull(confirmation);
        assertEquals(digest,FileTypeUtils.sha256(lab.c,target.uri));
    }

    private void respond(int button) {
        lab.test.runOnMainSync(()->{
            assertTrue(confirmation.isShowing());
            assertTrue(confirmation.getButton(button).performClick());
        });
        lab.test.waitForIdleSync();
        lab.waitFor("return from cleanup",()->screen.hasWindowFocus() && !CleanupSelection.inProgress()
                && screen.findViewById(R.id.deleteButton).isEnabled());
    }

    @Test public void cancelKeepsBoth() throws Exception {
        respond(DialogInterface.BUTTON_NEGATIVE);
        assertEquals(digest,FileTypeUtils.sha256(lab.c,kept.uri));
        assertEquals(digest,FileTypeUtils.sha256(lab.c,target.uri));
        assertEquals(2,scan.all.size());
        assertEquals(0L,scan.verifiedDeletedBytes);
    }

    @Test public void changedAfterPromptIsRejected() throws Exception {
        // The fixture provider holds size and timestamp constant.
        byte[] modified=payload.clone();
        modified[0]^=1;
        write(target.uri,modified);
        String changed=FileTypeUtils.sha256(lab.c,target.uri);
        assertNotEquals(digest,changed);
        respond(DialogInterface.BUTTON_POSITIVE);
        assertEquals(changed,FileTypeUtils.sha256(lab.c,target.uri));
        assertEquals(digest,FileTypeUtils.sha256(lab.c,kept.uri));
        assertEquals(2,scan.all.size());
        assertEquals(0L,scan.verifiedDeletedBytes);
    }

    @Test public void confirmedCleanupPreservesLastCopy() throws Exception {
        respond(DialogInterface.BUTTON_POSITIVE);
        Set<String> remaining=listedIds();
        assertFalse(remaining.contains(DocumentsContract.getDocumentId(target.uri)));
        assertTrue(remaining.contains(DocumentsContract.getDocumentId(kept.uri)));
        assertEquals(digest,FileTypeUtils.sha256(lab.c,kept.uri));
        assertEquals(1,scan.all.size());
        assertSame(kept,scan.all.get(0));
        assertFalse(scan.duplicates.contains(kept));
        assertFalse(scan.duplicateGroups.containsKey(digest));
        assertEquals(payload.length,scan.verifiedDeletedBytes);
        lab.test.runOnMainSync(()->{
            assertTrue(screen.findViewById(R.id.selectAllButton).performClick());
            assertFalse(screen.isSelected(kept));
            assertFalse(screen.canSelect(kept));
        });
    }

    @After public void restore() throws Exception {
        try {
            if(screen!=null) lab.close(screen);
            if (granted) {
                Set<String> remaining=listedIds();
                for(Uri uri:created) if(remaining.contains(DocumentsContract.getDocumentId(uri)))
                    assertTrue(DocumentsContract.deleteDocument(resolver,uri));
            }
        } finally {
            ScanStore.latest=previous;
            try { if(granted) grant.change("revoke"); }
            finally { lab.cleanup(); }
        }
    }
}
