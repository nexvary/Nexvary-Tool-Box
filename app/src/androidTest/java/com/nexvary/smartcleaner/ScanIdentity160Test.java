package com.nexvary.smartcleaner;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ScanIdentity160Test {
    private MediaItem item(Uri uri, long size) {
        return new MediaItem(uri, "same.bin", size, 0, "application/octet-stream", "");
    }

    @Test public void overlappingCollectionsAndDocumentRoots() {
        ScanResult result = new ScanResult();
        assertTrue(result.index(item(Uri.parse("content://media/external_primary/images/media/42"), 5)));
        assertFalse(result.index(item(Uri.parse("content://media/external_primary/file/42"), 5)));
        assertTrue(result.index(item(Uri.parse("content://media/aaaa-0001/file/42"), 5)));
        for (String root : new String[]{"dir", "dir/nested"}) {
            Uri tree = DocumentsContract.buildTreeDocumentUri("example.provider", root);
            Uri child = DocumentsContract.buildDocumentUriUsingTree(tree, "dir/nested/a");
            assertEquals("dir".equals(root), result.index(item(child, 5)));
        }
        assertEquals(3, result.coverage.discovered);
        assertEquals(15, result.totalBytes());
    }

    @Test public void emptyUnknownAndTruncatedContent() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File dir = Files.createTempDirectory(context.getCacheDir().toPath(), "scan160").toFile();
        ScanResult result = new ScanResult();
        try {
            for (int i = 0; i < 5; i++) {
                File f = new File(dir, Integer.toString(i));
                Files.write(f.toPath(), i < 2 ? new byte[0] : new byte[]{1});
                assertTrue(result.index(item(Uri.fromFile(f), new long[]{0, 0, -1, 1, 2}[i])));
            }
            new MediaScanner(context).analyze(result);
            assertEquals(2, result.duplicateGroups.size());
            for (List<MediaItem> group : result.duplicateGroups.values()) assertEquals(2, group.size());
            assertFalse(result.duplicates.contains(result.all.get(4)));
            assertEquals(1, result.coverage.unknownSize);
            assertEquals(4, result.coverage.scanned);
            assertEquals(1, result.coverage.failed);
            assertTrue(result.coverage.partial());
            assertEquals(80, result.coverage.percent());
        } finally {
            for (File f : dir.listFiles()) assertTrue(f.delete());
            assertTrue(dir.delete());
        }
    }

    @Test public void changedCopyRejectedEvenWithUnchangedSizeAndTimestamp() throws Exception {
        StorageGrantTest grant = new StorageGrantTest();
        Context context = grant.ctx;
        assertEquals(grant.pkg,context.getPackageName());
        android.content.ContentResolver resolver = context.getContentResolver();
        ScanResult original = ScanStore.latest;
        java.util.ArrayList<Uri> created = new java.util.ArrayList<>();
        String key = java.util.UUID.randomUUID().toString();
        byte[] bytes = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try {
            grant.change("grant");
            Uri root = DocumentsContract.buildDocumentUriUsingTree(grant.tree,"root");
            for (int n=0;n<2;n++) {
                Uri u = DocumentsContract.createDocument(resolver,root,"application/octet-stream","verify160-"+key+n);
                assertNotNull(u);
                created.add(u);
                try (java.io.OutputStream out=resolver.openOutputStream(u)) { out.write(bytes); }
            }
            ScanResult scan = new StorageTreeScanner(context).scan(grant.tree,false);
            ScanStore.latest = scan;
            String hash = FileTypeUtils.sha256(context,created.get(0));
            List<MediaItem> pair = scan.duplicateGroups.get(hash);
            assertNotNull(pair);
            assertEquals(2,pair.size());
            MediaItem keeper = pair.get(0), target = pair.get(1);
            CleanupSelection selection = new CleanupSelection(scan);
            CleanupVerifier verifier = new CleanupVerifier(context,selection);
            assertFalse(verifier.eligible(keeper));
            assertTrue(verifier.eligible(target));
            bytes[0] ^= 1;
            try (java.io.OutputStream out=resolver.openOutputStream(target.uri,"wt")) { out.write(bytes); }
            assertFalse(verifier.eligible(target));
            assertEquals(hash,FileTypeUtils.sha256(context,keeper.uri));
            assertNotEquals(hash,FileTypeUtils.sha256(context,target.uri));
            assertTrue(created.contains(target.uri));
            assertTrue(DocumentsContract.deleteDocument(resolver,target.uri));
            created.remove(target.uri);
            ScanStore.removeItems(java.util.Collections.singletonList(target));
            assertFalse(scan.duplicates.contains(keeper));
            assertFalse(new CleanupSelection(scan).available(keeper));
            assertEquals(hash,FileTypeUtils.sha256(context,keeper.uri));
        } finally {
            ScanStore.latest=original;
            try { for (Uri u : created) DocumentsContract.deleteDocument(resolver,u); }
            finally { grant.change("revoke"); }
        }
    }
}
