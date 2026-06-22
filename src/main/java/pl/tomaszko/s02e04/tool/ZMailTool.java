package pl.tomaszko.s02e04.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import pl.tomaszko.s02e04.config.AppProperties;
import pl.tomaszko.s02e04.service.ExplorationRefetchTracker;
import pl.tomaszko.s02e04.service.InboxListTracker;
import pl.tomaszko.s02e04.service.SeenMessageTracker;
import pl.tomaszko.s02e04.service.SolverOutcome;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class ZMailTool {

    private static final Logger log = LoggerFactory.getLogger("pl.tomaszko.s02e04.tool");

    private final AppProperties appProperties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final MessageContentCache messageContentCache;
    private final SeenMessageTracker seenMessageTracker;
    private final ExplorationRefetchTracker explorationRefetchTracker;
    private final InboxListTracker inboxListTracker;
    private final SolverOutcome solverOutcome;

    private boolean helpInvoked;

    public ZMailTool(
            AppProperties appProperties,
            RestClient restClient,
            ObjectMapper objectMapper,
            MessageContentCache messageContentCache,
            SeenMessageTracker seenMessageTracker,
            ExplorationRefetchTracker explorationRefetchTracker,
            InboxListTracker inboxListTracker,
            SolverOutcome solverOutcome) {
        this.appProperties = appProperties;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.messageContentCache = messageContentCache;
        this.seenMessageTracker = seenMessageTracker;
        this.explorationRefetchTracker = explorationRefetchTracker;
        this.inboxListTracker = inboxListTracker;
        this.solverOutcome = solverOutcome;
    }

    @Tool( name="zMailTool",
            description = "Explore mailbox via hub zMail API. Supply action and optional action-specific parameters.")
    public String zMailTool(String action, Map<String, Object> additionalParams) {
        if (action == null || action.isBlank()) {
            return errorJson("Action is required");
        }

        if ("help".equalsIgnoreCase(action)) {
            if (helpInvoked) {
                return errorJson("help action already invoked; second help call is not allowed");
            }
            helpInvoked = true;
        }

        if (isListAction(action)) {
            if (explorationRefetchTracker.isLimitReached(appProperties.getHub().getExplorationRefetchLimit())) {
                solverOutcome.markHardFailExploration();
                return errorJson("Exploration refetch limit reached");
            }
            explorationRefetchTracker.onListAction();
        }

        Map<String, Object> params = additionalParams != null ? additionalParams : Map.of();
        String rowId = extractRowId(params);

        if (rowId != null) {
            if (seenMessageTracker.isSeen(rowId)) {
                return errorJson("Message rowID already seen; re-read not allowed");
            }
            var cached = messageContentCache.get(rowId);
            if (cached.isPresent()) {
                log.warn("Returning cached message content for rowID={}", rowId);
                return cached.get();
            }
        }

        String responseBody = postToHub(action, params);

        if (rowId != null) {
            if (isHubError(responseBody)) {
                seenMessageTracker.markSeen(rowId);
                return errorJson("Message deleted or unavailable; rowID skipped");
            }
            messageContentCache.put(rowId, responseBody);
            seenMessageTracker.markSeen(rowId);
        }

        if (isListAction(action)) {
            inboxListTracker.updateRowIds(extractRowIds(responseBody));
        }

        return responseBody;
    }

    private boolean isListAction(String action) {
        return appProperties.getHub().getListAction().equalsIgnoreCase(action);
    }

    private String postToHub(String action, Map<String, Object> additionalParams) {
        ObjectNode request = objectMapper.createObjectNode();
        request.put("apikey", appProperties.getHub().getApiKey());
        request.put("action", action);
        additionalParams.forEach((key, value) -> request.set(key, objectMapper.valueToTree(value)));

        try {
            return restClient.post()
                    .uri(appProperties.getHub().getZmailUrl())
                    .header("Content-Type", "application/json")
                    .body(request.toString())
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            return body != null && !body.isBlank() ? body : errorJson("Hub error: HTTP " + ex.getStatusCode().value());
        } catch (Exception ex) {
            return errorJson("Hub error: " + ex.getMessage());
        }
    }

    private String extractRowId(Map<String, Object> params) {
        Object rowId = params.get("rowID");
        if (rowId == null) {
            rowId = params.get("rowId");
        }
        return rowId != null ? String.valueOf(rowId) : null;
    }

    private Set<String> extractRowIds(String responseBody) {
        Set<String> rowIds = new HashSet<>();
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            collectRowIds(root, rowIds);
        } catch (Exception ignored) {
        }
        return rowIds;
    }

    private void collectRowIds(JsonNode node, Set<String> rowIds) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                if ("rowID".equalsIgnoreCase(entry.getKey()) && entry.getValue().isValueNode()) {
                    rowIds.add(entry.getValue().asText());
                } else {
                    collectRowIds(entry.getValue(), rowIds);
                }
            });
        } else if (node.isArray()) {
            node.forEach(child -> collectRowIds(child, rowIds));
        }
    }

    private boolean isHubError(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return true;
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            if (root.has("error")) {
                return true;
            }
            if (root.has("status") && "error".equalsIgnoreCase(root.get("status").asText())) {
                return true;
            }
        } catch (Exception ignored) {
        }
        String lower = responseBody.toLowerCase();
        return lower.contains("not found") || lower.contains("deleted") || lower.contains("unavailable");
    }

    private String errorJson(String message) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", message);
        try {
            return objectMapper.writeValueAsString(error);
        } catch (Exception ex) {
            return "{\"error\":\"" + message.replace("\"", "\\\"") + "\"}";
        }
    }
}
