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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;

class AiServiceTest {

    private final DeepSeekProperties properties = new DeepSeekProperties();
    private final CapturingGateway gateway = new CapturingGateway();
    private final OperationAnalysisService operationAnalysisService = mock(OperationAnalysisService.class);
    private final AiService service = new AiService(gateway, properties, new ObjectMapper(), operationAnalysisService);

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

    @Test
    void draftIntentBuildsDraftAndRequiresManualSubmission() {
        AiChatResponse response = service.chat(new AiChatRequest("请生成报修说明", "draft_repair", null, null), loginUser());

        assertThat(response.intent()).isEqualTo("draft_repair");
        assertThat(response.draft()).isNotNull();
        assertThat(response.draft().fields()).containsEntry("faultDesc", "ok");
        assertThat(response.warnings()).contains("草稿仅供参考，请在页面中手动确认后提交。");
        assertThat(gateway.messages.toString()).contains("草稿").contains("手动确认提交").contains("不自动执行");
    }

    @Test
    void approvalDraftKeepsOnlyTheSubmitReadyComment() {
        gateway.responseContent = "**草稿（请手动确认后提交）**\n\n审批意见：同意借用。请按时归还并做好登记。"
            + "\n\n**风险提醒：** 借用时段仅 1 分钟，请确认时长是否合理。\n\n请登录系统手动点击通过。";

        AiChatResponse response = service.chat(new AiChatRequest("起草审批意见", "draft_approval", null, null), loginUser());

        assertThat(response.draft().fields()).containsEntry("approvalComment", "同意借用。请按时归还并做好登记。");
        assertThat(gateway.messages.toString()).contains("直接填入审批意见输入框").contains("不要使用 Markdown")
            .contains("已通过本次审批草稿授权校验");
    }

    @Test
    void approvalDraftDropsAnIncorrectPermissionRefusal() {
        gateway.responseContent = "当前页面您有耗材查看权限，但无权直接审批耗材申请。请转交有权限的用户提交。";

        AiChatResponse response = service.chat(new AiChatRequest("起草审批意见", "draft_approval", null, null), loginUser());

        assertThat(response.draft().fields()).containsEntry("approvalComment", "");
    }

    @Test
    void safetyDraftKeepsOnlyTheRectificationDescription() {
        gateway.responseContent = "根据当前页面数据，有两条安全事件。\n\n**整改要求：**\n- 立即整理 A301 插排线缆并固定。\n- 排查用电设备是否超负荷。\n**整改时限：** 3 个工作日内。\n**提醒：** 请手动提交。";

        AiChatResponse response = service.chat(new AiChatRequest("起草整改说明", "draft_safety", null, null), loginUser());

        assertThat(response.draft().fields()).containsEntry("description", "立即整理 A301 插排线缆并固定。\n排查用电设备是否超负荷。");
        assertThat(gateway.messages.toString()).contains("直接填入安全事件的描述输入框");
    }

    @Test
    void unauthorizedIntentDoesNotCallGateway() {
        LoginUser student = loginUser("student");
        int callCount = gateway.callCount;

        AiChatResponse response = service.chat(new AiChatRequest("生成审批意见", "draft_approval", null, null), student);

        assertThat(response.content()).isEqualTo("当前账号无权限查看或操作");
        assertThat(gateway.callCount).isEqualTo(callCount);
    }

    @Test
    void capabilitiesDifferByUserType() {
        assertThat(service.capabilities(loginUser()).actions()).extracting(item -> item.intent())
            .contains("draft_approval", "draft_safety", "draft_repair");
        assertThat(service.capabilities(loginUser("student")).actions()).extracting(item -> item.intent())
            .contains("draft_repair", "draft_reservation", "draft_material")
            .doesNotContain("draft_approval", "draft_safety");
    }

    @Test
    void operationAnalysisUsesStructuredFactsAndKeepsThemInPrompt() {
        AiChatResponse.Analysis analysis = new AiChatResponse.Analysis(
            "已完成运营分析。", "统计范围：当前时点；最近7天。",
            List.of(new AiChatResponse.Metric("待审批耗材申请", 2, "当前实时状态")),
            List.of("耗材申请待处理 2 条。"), List.of("优先处理耗材申请待办。"), List.of("耗材")
        );
        when(operationAnalysisService.analyze(any(LoginUser.class), nullable(String.class))).thenReturn(analysis);

        AiChatResponse response = service.chat(new AiChatRequest("分析当前运营数据", "analyze_operations", null, null), loginUser());

        assertThat(response.analysis()).isEqualTo(analysis);
        assertThat(response.draft()).isNull();
        assertThat(gateway.messages.toString()).contains("待审批耗材申请").contains("不得编造数值");
    }

    private static LoginUser loginUser() {
        return loginUser("admin");
    }

    private static LoginUser loginUser(String userType) {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRealName("管理员");
        user.setUserType(userType);
        user.setStatus("enabled");
        return new LoginUser(user, List.of("ROLE_" + userType.toUpperCase()), List.of("dashboard:view", "system:view"));
    }

    private static class CapturingGateway implements DeepSeekGateway {
        private List<DeepSeekMessage> messages = List.of();
        private int callCount;
        private String responseContent = "ok";

        @Override
        public AiChatResponse chat(List<DeepSeekMessage> messages) {
            this.messages = messages;
            callCount++;
            return new AiChatResponse(responseContent, "deepseek-v4-flash", null, null);
        }
    }
}
