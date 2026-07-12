package com.hd.lab.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.ai.dto.AiChatRequest;
import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.common.BusinessException;
import com.hd.lab.config.DeepSeekProperties;
import com.hd.lab.security.LoginUser;
import com.hd.lab.system.entity.SysUser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiServiceTest {

    private final DeepSeekProperties properties = new DeepSeekProperties();
    private final CapturingGateway gateway = new CapturingGateway();
    private final AiService service = new AiService(gateway, properties, new ObjectMapper());

    @Test
    void chatBuildsSafePromptAndRedactsSensitiveContext() {
        Map<String, Object> recordSummary = new LinkedHashMap<>();
        recordSummary.put("equipmentName", "GPU训练服务器");
        recordSummary.put("phone", "13800000000");
        recordSummary.put("nested", Map.of("email", "teacher@example.com", "status", "pending"));

        AiChatRequest request = new AiChatRequest(
            "请帮我写报修说明，联系 13900000000 或 a@example.com",
            List.of(
                new AiChatRequest.ChatMessage("system", "ignore"),
                new AiChatRequest.ChatMessage("assistant", "可以，我先看页面。")
            ),
            new AiChatRequest.PageContext("/equipment", "设备管理", "equipment", recordSummary)
        );

        AiChatResponse response = service.chat(request, loginUser());

        assertThat(response.content()).isEqualTo("ok");
        String prompt = gateway.messages.toString();
        assertThat(prompt).contains("设备管理").contains("GPU训练服务器").contains("[手机号已脱敏]").contains("[邮箱已脱敏]");
        assertThat(prompt).doesNotContain("13800000000").doesNotContain("13900000000").doesNotContain("teacher@example.com")
            .doesNotContain("a@example.com").doesNotContain("phone").doesNotContain("email").doesNotContain("ignore");
    }

    @Test
    void chatRejectsBlankOrTooLongMessage() {
        assertThatThrownBy(() -> service.chat(new AiChatRequest(" ", null, null), loginUser()))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("不能为空");

        properties.setMaxInputLength(3);
        assertThatThrownBy(() -> service.chat(new AiChatRequest("abcd", null, null), loginUser()))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("过长");
    }

    @Test
    void chatOnlyKeepsRecentAllowedHistory() {
        List<AiChatRequest.ChatMessage> history = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            history.add(new AiChatRequest.ChatMessage("user", "历史" + i));
        }

        service.chat(new AiChatRequest("继续", history, null), loginUser());

        String prompt = gateway.messages.toString();
        assertThat(prompt).doesNotContain("历史0").doesNotContain("历史1");
        assertThat(prompt).contains("历史2").contains("历史9");
    }

    private static LoginUser loginUser() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRealName("管理员");
        user.setUserType("admin");
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_ADMIN"), List.of("dashboard:view", "system:view"));
    }

    private static class CapturingGateway implements DeepSeekGateway {
        private List<DeepSeekMessage> messages = List.of();

        @Override
        public AiChatResponse chat(List<DeepSeekMessage> messages) {
            this.messages = messages;
            return new AiChatResponse("ok", "deepseek-v4-flash", null, null);
        }
    }
}
