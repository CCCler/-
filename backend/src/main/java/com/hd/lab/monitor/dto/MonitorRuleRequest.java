package com.hd.lab.monitor.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MonitorRuleRequest(@NotBlank String ruleCode, @NotBlank String ruleName, @NotBlank String metricCode,
                                 @NotBlank String nodeKey, @NotBlank String dimensionType, @NotBlank String dimensionKey,
                                 @NotBlank String operator, @NotNull Double thresholdValue, @NotBlank String severity,
                                 @Min(1) int consecutiveTriggerCount, @Min(1) int consecutiveRecoverCount,
                                 @Min(60) int evaluationIntervalSeconds, boolean enabled, @NotNull Integer version) {}
