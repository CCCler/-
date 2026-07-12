package com.hd.lab.monitor.service;

import com.hd.lab.monitor.model.MonitorRule;
import java.time.LocalDateTime;

public final class MonitorRulePolicy {
    private MonitorRulePolicy() {}

    public static boolean isDue(MonitorRule rule, LocalDateTime collectedAt) {
        if (rule.getEvaluationIntervalSeconds() < 60) throw new IllegalArgumentException("evaluation interval must be at least 60 seconds");
        return rule.getLastEvaluatedAt() == null || !collectedAt.isBefore(rule.getLastEvaluatedAt().plusSeconds(rule.getEvaluationIntervalSeconds()));
    }

    public static void resetState(MonitorRule rule) {
        rule.setCurrentTriggerCount(0);
        rule.setCurrentRecoverCount(0);
        rule.setLastValue(null);
        rule.setLastEvaluatedAt(null);
    }
}
