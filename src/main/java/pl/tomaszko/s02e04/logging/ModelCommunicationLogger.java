package pl.tomaszko.s02e04.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class ModelCommunicationLogger {

    private static final Logger log = LoggerFactory.getLogger("pl.tomaszko.s02e04.model");

    public void logRequest(String systemPrompt, List<Message> messages) {
        log.info("System prompt: {}", systemPrompt);
        log.info("Messages payload: {}", formatMessages(messages));
    }

    public void logResponse(ChatResponse response) {
        if (response == null) {
            log.info("Model response: null");
            return;
        }
        log.info("Model response: {}", response);
    }

    private String formatMessages(List<Message> messages) {
        return messages.stream()
                .map(message -> message.getMessageType() + ": " + message.getText())
                .collect(Collectors.joining(" | "));
    }
}
