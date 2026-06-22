package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SeenMessageTracker {

    private final Set<String> seenRowIds = ConcurrentHashMap.newKeySet();

    public boolean isSeen(String rowId) {
        return seenRowIds.contains(rowId);
    }

    public void markSeen(String rowId) {
        seenRowIds.add(rowId);
    }

    public Set<String> getSeenRowIds() {
        return Collections.unmodifiableSet(seenRowIds);
    }

    public boolean allSeen(Set<String> rowIds) {
        if (rowIds.isEmpty()) {
            return false;
        }
        return seenRowIds.containsAll(rowIds);
    }
}
