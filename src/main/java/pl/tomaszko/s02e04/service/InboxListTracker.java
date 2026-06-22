package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InboxListTracker {

    private final Set<String> lastListRowIds = ConcurrentHashMap.newKeySet();

    public void updateRowIds(Set<String> rowIds) {
        lastListRowIds.clear();
        lastListRowIds.addAll(rowIds);
    }

    public Set<String> getLastListRowIds() {
        return Collections.unmodifiableSet(lastListRowIds);
    }
}
