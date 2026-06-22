package pl.tomaszko.s02e04.tool;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MessageContentCache {

    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    public Optional<String> get(String rowId) {
        return Optional.ofNullable(cache.get(rowId));
    }

    public void put(String rowId, String contentJson) {
        cache.put(rowId, contentJson);
    }
}
