package com.nexvary.smartcleaner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** All vault writers share the application process. Register before exposing a stage to the sweeper. */
final class VaultStages {
    private static final Set<File> live = new HashSet<>();
    private static final Pattern OWNED = Pattern.compile("vault-161-[0-9]+[.]part");
    private static final Pattern LEGACY = Pattern.compile("vault-[0-9]+[.]part");

    static synchronized File create(File directory) throws IOException {
        File stage=File.createTempFile("vault-161-", ".part", directory.getCanonicalFile());
        live.add(stage);
        return stage;
    }

    static synchronized void release(File stage) {
        live.remove(stage);
        stage.delete();
    }

    static void sweep(File directory,long cutoff) {
        if (Files.isSymbolicLink(directory.toPath())) return;
        File[] entries=directory.listFiles();
        if (entries==null) return;
        for (File entry:entries) {
            String name=entry.getName();
            if (!OWNED.matcher(name).matches() && !(LEGACY.matcher(name).matches()
                    && entry.lastModified()>0 && entry.lastModified()<cutoff)) continue;
            synchronized (VaultStages.class) {
                try {
                    if (Files.isRegularFile(entry.toPath(), LinkOption.NOFOLLOW_LINKS)
                            && !live.contains(entry.getCanonicalFile())) Files.deleteIfExists(entry.toPath());
                } catch (IOException ignored) { /* retry at the next process start */ }
            }
        }
    }
}
