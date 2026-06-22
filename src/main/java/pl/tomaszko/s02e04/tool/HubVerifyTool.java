package pl.tomaszko.s02e04.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import pl.tomaszko.s02e04.config.AppProperties;
import pl.tomaszko.s02e04.service.ClueCandidateStore;
import pl.tomaszko.s02e04.service.ClueFormatValidator;
import pl.tomaszko.s02e04.service.SolverOutcome;
import pl.tomaszko.s02e04.service.VerificationAttemptTracker;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class HubVerifyTool {

    private static final int MAX_TRANSIENT_RETRIES = 3;

    private final AppProperties appProperties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ClueFormatValidator clueFormatValidator;
    private final VerificationAttemptTracker verificationAttemptTracker;
    private final ClueCandidateStore clueCandidateStore;
    private final SolverOutcome solverOutcome;

    public HubVerifyTool(
            AppProperties appProperties,
            RestClient restClient,
            ObjectMapper objectMapper,
            ClueFormatValidator clueFormatValidator,
            VerificationAttemptTracker verificationAttemptTracker,
            ClueCandidateStore clueCandidateStore,
            SolverOutcome solverOutcome) {
        this.appProperties = appProperties;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.clueFormatValidator = clueFormatValidator;
        this.verificationAttemptTracker = verificationAttemptTracker;
        this.clueCandidateStore = clueCandidateStore;
        this.solverOutcome = solverOutcome;
    }

    @Tool( name="hubVerifyTool",
            description = "Submit password, date (YYYY-MM-DD), and confirmationCode (SEC- + 32 chars) for verification.")
    public String hubVerifyTool(String password, String date, String confirmationCode) {
        int limit = appProperties.getHub().getVerificationLimit();

        if (!verificationAttemptTracker.canAttempt(limit)) {
            solverOutcome.markHardFailVerification();
            return errorJson("Verification limit reached without flag");
        }

        Optional<String> validationError = clueFormatValidator.validateAll(password, date, confirmationCode);
        if (validationError.isPresent()) {
            return errorJson(validationError.get());
        }

        String responseBody;
        try {
            responseBody = postWithRetry(password, date, confirmationCode);
        } catch (TransientHubException ex) {
            return errorJson("Hub temporarily unavailable; retry verification without consuming an attempt");
        }

        verificationAttemptTracker.recordCompleted();
        solverOutcome.extractFlag(responseBody).ifPresent(solverOutcome::markSuccess);

        if (verificationAttemptTracker.isLimitReached(limit) && solverOutcome.isRunning()) {
            solverOutcome.markHardFailVerification();
        }

        return responseBody;
    }

    public String candidatesContext() {
        try {
            return objectMapper.writeValueAsString(clueCandidateStore.getAll());
        } catch (Exception ex) {
            return clueCandidateStore.getAll().toString();
        }
    }

    private String postWithRetry(String password, String date, String confirmationCode) {
        RuntimeException lastFailure = null;
        for (int attempt = 0; attempt < MAX_TRANSIENT_RETRIES; attempt++) {
            try {
                return postVerify(password, date, confirmationCode);
            } catch (TransientHubException ex) {
                lastFailure = ex;
            }
        }
        throw lastFailure != null ? lastFailure : new TransientHubException("Hub unavailable after retries");
    }

    private String postVerify(String password, String date, String confirmationCode) {
        ObjectNode request = objectMapper.createObjectNode();
        request.put("apikey", appProperties.getHub().getApiKey());
        request.put("task", "mailbox");
        ObjectNode answer = objectMapper.createObjectNode();
        answer.put("password", password);
        answer.put("date", date);
        answer.put("confirmation_code", confirmationCode);
        request.set("answer", answer);

        try {
            String body = restClient.post()
                    .uri(appProperties.getHub().getVerifyUrl())
                    .header("Content-Type", "application/json")
                    .body(request.toString())
                    .retrieve()
                    .body(String.class);
            return body != null ? body : "";
        } catch (RestClientResponseException ex) {
            if (isTransient(ex.getStatusCode().value())) {
                throw new TransientHubException("Transient hub error: HTTP " + ex.getStatusCode().value(), ex);
            }
            String body = ex.getResponseBodyAsString();
            return body != null && !body.isBlank() ? body : errorJson("Hub error: HTTP " + ex.getStatusCode().value());
        } catch (Exception ex) {
            throw new TransientHubException("Transient hub error: " + ex.getMessage(), ex);
        }
    }

    private boolean isTransient(int statusCode) {
        return statusCode >= 500 || statusCode == 408 || statusCode == 429;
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

    private static class TransientHubException extends RuntimeException {
        TransientHubException(String message) {
            super(message);
        }

        TransientHubException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
