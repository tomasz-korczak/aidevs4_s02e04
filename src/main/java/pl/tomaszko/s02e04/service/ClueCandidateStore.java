package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class ClueCandidateStore {

    private final Map<String, Set<String>> candidates = new ConcurrentHashMap<>();

    public boolean store(String clueType, String value) {
        return candidates.computeIfAbsent(clueType, key -> ConcurrentHashMap.newKeySet()).add(value);
    }

    public List<String> get(String clueType) {
        Set<String> values = candidates.get(clueType);
        if (values == null) {
            return List.of();
        }
        return List.copyOf(values);
    }

    public Map<String, List<String>> getAll() {
        return candidates.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> List.copyOf(e.getValue())));
    }

    public int distinctTypeCount() {
        return (int) candidates.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .count();
    }

    public Set<String> getTypes() {
        return Collections.unmodifiableSet(candidates.keySet());
    }
}
