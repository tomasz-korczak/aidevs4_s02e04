package pl.tomaszko.s02e04.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import pl.tomaszko.s02e04.service.ClueCandidateStore;
import pl.tomaszko.s02e04.service.ExplorationRefetchTracker;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class ReportClueCandidateTool {

    private static final Set<String> VALID_TYPES = Set.of("date", "password", "confirmation_code");

    private final ClueCandidateStore clueCandidateStore;
    private final ExplorationRefetchTracker explorationRefetchTracker;
    private final ObjectMapper objectMapper;

    public ReportClueCandidateTool(
            ClueCandidateStore clueCandidateStore,
            ExplorationRefetchTracker explorationRefetchTracker,
            ObjectMapper objectMapper) {
        this.clueCandidateStore = clueCandidateStore;
        this.explorationRefetchTracker = explorationRefetchTracker;
        this.objectMapper = objectMapper;
    }

    @Tool( name="reportClueCandidate",
            description = "Report a clue candidate found in email content. clueType: date, password, or confirmation_code.")
    public String reportClueCandidate(String clueType, String value) {
        if (clueType == null || !VALID_TYPES.contains(clueType)) {
            return ack(false, clueType, value, false, "Invalid clueType; expected date, password, or confirmation_code");
        }
        if (value == null || value.isBlank()) {
            return ack(false, clueType, value, false, "Value must not be blank");
        }

        boolean isNew = clueCandidateStore.store(clueType, value);
        if (isNew) {
            explorationRefetchTracker.reset();
        }
        return ack(true, clueType, value, isNew, null);
    }

    private String ack(boolean stored, String clueType, String value, boolean newCandidate, String error) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("stored", stored);
        response.put("clueType", clueType);
        response.put("value", value);
        response.put("newCandidate", newCandidate);
        if (error != null) {
            response.put("error", error);
        }
        try {
            return objectMapper.writeValueAsString(response);
        } catch (Exception ex) {
            return "{\"stored\":" + stored + ",\"newCandidate\":" + newCandidate + "}";
        }
    }
}
