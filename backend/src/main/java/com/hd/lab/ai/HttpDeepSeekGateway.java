package com.hd.lab.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.config.DeepSeekProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class HttpDeepSeekGateway implements DeepSeekGateway {

    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public HttpDeepSeekGateway(DeepSeekProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
            .build();
    }

    @Override
    public AiChatResponse chat(List<DeepSeekMessage> messages) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "AI 服务暂未配置 API Key，请联系管理员配置 DEEPSEEK_API_KEY");
        }

        try {
            String endpoint = properties.getBaseUrl().replaceAll("/+$", "") + "/chat/completions";
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", properties.getModel());
            payload.put("messages", messages);
            payload.put("temperature", 0.3);
            payload.put("max_tokens", properties.getMaxOutputTokens());

            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(ErrorCode.SERVER_ERROR, "AI 服务暂不可用，请稍后重试");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new BusinessException(ErrorCode.SERVER_ERROR, "AI 服务返回为空，请稍后重试");
            }

            JsonNode usage = root.path("usage");
            return new AiChatResponse(
                content,
                root.path("model").asText(properties.getModel()),
                null,
                new AiChatResponse.Usage(
                    intOrNull(usage, "prompt_tokens"),
                    intOrNull(usage, "completion_tokens"),
                    intOrNull(usage, "total_tokens")
                )
            );
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(ErrorCode.SERVER_ERROR, "AI 服务暂不可用，请稍后重试");
        }
    }

    private static Integer intOrNull(JsonNode node, String field) {
        return node.has(field) ? node.path(field).asInt() : null;
    }
}
