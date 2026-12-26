package com.nexvary.smartcleaner;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One screen's state. Never attach selections to the shared scan. */
final class CleanupSelection {
    private static volatile CleanupSelection active;
    final ScanResult scan;

    // Only one operation can own destructive access, even if a new scan replaces
    // the previous one before Android returns from a permission dialog.
    boolean acquire() {
        synchronized (CleanupSelection.class) {
            if (active != null || scan.cleanupActive || scan.readOnly || scan != ScanStore.latest) return false;
            active = this;
            scan.cleanupActive = true;
            return true;
        }
    }

    boolean current() { return active == this && scan == ScanStore.latest && !scan.readOnly; }

    void release() {
        synchronized (CleanupSelection.class) {
            if (active != this) return;
            scan.cleanupActive = false;
            active = null;
        }
    }

    static boolean inProgress() { return active != null; }

    final Set<MediaItem> checked = new HashSet<>();
    private final Map<MediaItem,String> groups = new HashMap<>();
    private final Map<String,Integer> numbers = new HashMap<>();

    CleanupSelection(ScanResult scan) {
        this.scan = scan;
        for (Map.Entry<String,List<MediaItem>> entry : scan.duplicateGroups.entrySet()) {
            List<MediaItem> members = entry.getValue();
            if (members.isEmpty()) continue;
            numbers.put(entry.getKey(), numbers.size()+1);
            for (MediaItem member : members) groups.put(member, entry.getKey());
        }
    }

    String digest(MediaItem item) { return groups.get(item); }
    int number(MediaItem item) { return numbers.getOrDefault(groups.get(item),0); }
    MediaItem keeper(MediaItem item) {
        List<MediaItem> members = scan.duplicateGroups.get(groups.get(item));
        return members == null || members.isEmpty() ? null : members.get(0);
    }
    void keep(MediaItem item) {
        String group = groups.get(item);
        if (group == null) return;
        List<MediaItem> members = scan.duplicateGroups.get(group);
        if (members == null || !members.contains(item) || scan.cleanupActive) return;
        java.util.Collections.swap(members,0,members.indexOf(item));
        checked.remove(item);
    }

    boolean available(MediaItem item) {
        return !scan.readOnly && !scan.unreadable.contains(item) && keeper(item) != item && !scan.survivors.contains(item) && !scan.protectedItems.contains(item);
    }

    void select(MediaItem item, boolean value) {
        if (value && available(item)) checked.add(item);
        else checked.remove(item);
    }
}
