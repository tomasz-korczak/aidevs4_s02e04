package pl.tomaszko.s02e04.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import pl.tomaszko.s02e04.config.AppProperties;
import pl.tomaszko.s02e04.logging.ModelCommunicationLogger;
import pl.tomaszko.s02e04.tool.HubVerifyTool;

import java.util.ArrayList;
import java.util.List;

@Service
public class CtfSolverService {

    private static final int MAX_ROUNDS = 200;

    private final ChatClient chatClient;
    private final ToolCallbackProvider toolCallbackProvider;
    private final AppProperties appProperties;
    private final ModelCommunicationLogger modelCommunicationLogger;
    private final SolverOutcome solverOutcome;
    private final SeenMessageTracker seenMessageTracker;
    private final InboxListTracker inboxListTracker;
    private final ClueCandidateStore clueCandidateStore;
    private final ExplorationRefetchTracker explorationRefetchTracker;
    private final VerificationAttemptTracker verificationAttemptTracker;
    private final HubVerifyTool hubVerifyTool;

    public CtfSolverService(
            ChatClient chatClient,
            ToolCallbackProvider toolCallbackProvider,
            AppProperties appProperties,
            ModelCommunicationLogger modelCommunicationLogger,
            SolverOutcome solverOutcome,
            SeenMessageTracker seenMessageTracker,
            InboxListTracker inboxListTracker,
            ClueCandidateStore clueCandidateStore,
            ExplorationRefetchTracker explorationRefetchTracker,
            VerificationAttemptTracker verificationAttemptTracker,
            HubVerifyTool hubVerifyTool) {
        this.chatClient = chatClient;
        this.toolCallbackProvider = toolCallbackProvider;
        this.appProperties = appProperties;
        this.modelCommunicationLogger = modelCommunicationLogger;
        this.solverOutcome = solverOutcome;
        this.seenMessageTracker = seenMessageTracker;
        this.inboxListTracker = inboxListTracker;
        this.clueCandidateStore = clueCandidateStore;
        this.explorationRefetchTracker = explorationRefetchTracker;
        this.verificationAttemptTracker = verificationAttemptTracker;
        this.hubVerifyTool = hubVerifyTool;
    }

    public void solve() {
        String systemPrompt = appProperties.getSystemPrompt();
        List<Message> messages = new ArrayList<>();
        messages.add(new UserMessage(
                "Begin exploring the mailbox to find the three clues and obtain the flag. "
                        + "Start with zMailTool help, then list and read messages."));

        for (int round = 0; round < MAX_ROUNDS && solverOutcome.isRunning(); round++) {
            checkTerminalLimits();
            if (!solverOutcome.isRunning()) {
                break;
            }

            if (shouldInjectRefetchNudge()) {
                messages.add(new SystemMessage(
                        "All messages from the last inbox list have been read, but fewer than three clue types "
                                + "have been reported. Re-fetch the inbox list using zMailTool and inspect only "
                                + "new messages."));
            }

            if (!clueCandidateStore.getAll().isEmpty()) {
                messages.add(new SystemMessage("Stored clue candidates for hubVerifyTool: "
                        + hubVerifyTool.candidatesContext()));
            }

            modelCommunicationLogger.logRequest(systemPrompt, messages);

            ChatResponse response = chatClient.prompt()
                    .system(systemPrompt)
                    .messages(messages)
                    .toolCallbacks(toolCallbackProvider)
                    .call()
                    .chatResponse();

            modelCommunicationLogger.logResponse(response);

            if (response != null && response.getResult() != null) {
                AssistantMessage assistantMessage = response.getResult().getOutput();
                messages.add(assistantMessage);
                solverOutcome.extractFlag(assistantMessage.getText()).ifPresent(solverOutcome::markSuccess);
            }

            checkTerminalLimits();
        }
    }

    private void checkTerminalLimits() {
        if (explorationRefetchTracker.isLimitReached(appProperties.getHub().getExplorationRefetchLimit())) {
            solverOutcome.markHardFailExploration();
        }
        if (verificationAttemptTracker.isLimitReached(appProperties.getHub().getVerificationLimit())
                && solverOutcome.isRunning()) {
            solverOutcome.markHardFailVerification();
        }
    }

    private boolean shouldInjectRefetchNudge() {
        var lastListRowIds = inboxListTracker.getLastListRowIds();
        if (lastListRowIds.isEmpty()) {
            return false;
        }
        if (!seenMessageTracker.allSeen(lastListRowIds)) {
            return false;
        }
        return clueCandidateStore.distinctTypeCount() < 3;
    }
}
