package com.hd.lab.ai.dto;

import java.util.List;

public record AiCapabilityResponse(List<Action> actions) {

    public record Action(
        String intent,
        String label,
        String module,
        String prompt,
        boolean draft
    ) {
    }
}
