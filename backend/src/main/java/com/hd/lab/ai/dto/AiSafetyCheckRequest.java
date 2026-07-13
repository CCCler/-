package com.hd.lab.ai.dto;

import jakarta.validation.constraints.AssertTrue;

public record AiSafetyCheckRequest(
    @AssertTrue(message = "请完成全部安全检查项") Boolean confirmedSafe
) {
}
