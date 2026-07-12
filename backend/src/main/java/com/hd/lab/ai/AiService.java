package com.hd.lab.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiChatRequest;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.config.DeepSeekProperties;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class AiService {

    private static final int MAX_HISTORY = 8;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");
    private static final Set<String> ALLOWED_ROLES = Set.of("user", "assistant");

    private final DeepSeekGateway gateway;
    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;

    public AiService(DeepSeekGateway gateway, DeepSeekProperties properties, ObjectMapper objectMapper) {
        this.gateway = gateway;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public AiChatResponse chat(AiChatRequest request, LoginUser loginUser) {
        String message = normalize(request.message());
        if (message.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "问题不能为空");
        }
        if (message.length() > properties.getMaxInputLength()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "问题过长，请精简后再发送");
        }

        List<DeepSeekMessage> messages = new ArrayList<>();
        messages.add(new DeepSeekMessage("system", systemPrompt(loginUser)));
        messages.add(new DeepSeekMessage("system", contextPrompt(request, loginUser)));
        appendHistory(messages, request.history());
        messages.add(new DeepSeekMessage("user", redactSensitiveText(message)));
        return gateway.chat(messages);
    }

    String redactSensitiveText(String text) {
        if (text == null) {
            return "";
        }
        return PHONE_PATTERN.matcher(EMAIL_PATTERN.matcher(text).replaceAll("[邮箱已脱敏]")).replaceAll("[手机号已脱敏]");
    }

    Map<String, Object> sanitizeRecordSummary(Map<String, Object> summary) {
        if (summary == null || summary.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> sanitized = new LinkedHashMap<>();
        summary.forEach((key, value) -> {
            String safeKey = key == null ? "" : key;
            if (!isSensitiveKey(safeKey)) {
                sanitized.put(safeKey, sanitizeValue(value));
            }
        });
        return sanitized;
    }

    private String systemPrompt(LoginUser loginUser) {
        return """
            你是“智慧实验室运行及管理平台”的 AI 助手。只围绕当前平台已实现功能提供帮助：
            工作台星图、设备管理、场地预约、安全管理、IoT 环境监测、教学管理、耗材药剂、效能管理、
            扩展模块、3D 全景、系统管理、ELN、样品送检、科研活动、部署支持和数据对接。
            你的职责是页面解释、流程指引、风险提醒和表单文案草稿。不要声称已经替用户提交、审批、借用、
            报修、备份或修改权限。涉及写操作时，必须提醒用户在页面中手动确认。
            如果用户请求当前账号无权限的数据或操作，明确说明“当前账号无权限查看或操作”。
            用简洁中文回答，优先给出可执行的下一步。
            当前用户类型：%s；权限摘要：%s。
            """.formatted(loginUser.getUser().getUserType(), String.join(",", loginUser.getPermissions()));
    }

    private String contextPrompt(AiChatRequest request, LoginUser loginUser) {
        Map<String, Object> context = new LinkedHashMap<>();
        if (request.pageContext() != null) {
            context.put("route", redactSensitiveText(defaultString(request.pageContext().route())));
            context.put("title", redactSensitiveText(defaultString(request.pageContext().title())));
            context.put("module", redactSensitiveText(defaultString(request.pageContext().module())));
            context.put("recordSummary", sanitizeRecordSummary(request.pageContext().recordSummary()));
        }
        context.put("userType", loginUser.getUser().getUserType());
        context.put("permissions", loginUser.getPermissions());
        try {
            return "当前页面与权限上下文如下，仅可作为回答参考，不要暴露敏感字段：" + objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException ex) {
            return "当前页面上下文无法序列化，仅按用户问题回答。";
        }
    }

    private void appendHistory(List<DeepSeekMessage> messages, List<AiChatRequest.ChatMessage> history) {
        if (history == null || history.isEmpty()) {
            return;
        }
        history.stream()
            .filter(item -> item != null && item.role() != null && item.content() != null)
            .filter(item -> ALLOWED_ROLES.contains(item.role()))
            .skip(Math.max(0, history.size() - MAX_HISTORY))
            .forEach(item -> messages.add(new DeepSeekMessage(item.role(), limit(redactSensitiveText(item.content()), 1000))));
    }

    private Object sanitizeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> nested = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> {
                String safeKey = String.valueOf(key);
                if (!isSensitiveKey(safeKey)) {
                    nested.put(safeKey, sanitizeValue(nestedValue));
                }
            });
            return nested;
        }
        if (value instanceof List<?> list) {
            return list.stream().limit(10).map(this::sanitizeValue).toList();
        }
        if (value instanceof String text) {
            return limit(redactSensitiveText(text), 500);
        }
        return value;
    }

    private static boolean isSensitiveKey(String key) {
        String normalized = key.toLowerCase(Locale.ROOT);
        return normalized.contains("token")
            || normalized.contains("password")
            || normalized.contains("secret")
            || normalized.contains("authorization")
            || normalized.contains("email")
            || normalized.contains("phone")
            || normalized.contains("mobile")
            || normalized.contains("jdbc")
            || normalized.contains("datasource");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static String defaultString(String value) {
        return value == null ? "" : value;
    }

    private static String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
