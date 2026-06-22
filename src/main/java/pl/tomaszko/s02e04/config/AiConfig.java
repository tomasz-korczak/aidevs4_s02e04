package pl.tomaszko.s02e04.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import pl.tomaszko.s02e04.tool.HubVerifyTool;
import pl.tomaszko.s02e04.tool.ReportClueCandidateTool;
import pl.tomaszko.s02e04.tool.ZMailTool;

@Configuration
@EnableAspectJAutoProxy
@EnableConfigurationProperties(AppProperties.class)
public class AiConfig {

    @Bean
    public ToolCallbackProvider toolCallbackProvider(
            ZMailTool zMailTool,
            ReportClueCandidateTool reportClueCandidateTool,
            HubVerifyTool hubVerifyTool) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(zMailTool, reportClueCandidateTool, hubVerifyTool)
                .build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder chatClientBuilder, ToolCallbackProvider toolCallbackProvider) {
        return chatClientBuilder
                .defaultToolCallbacks(toolCallbackProvider)
                .build();
    }
}
