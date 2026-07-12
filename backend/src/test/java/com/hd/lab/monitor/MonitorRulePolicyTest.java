package com.hd.lab.monitor;

import com.hd.lab.monitor.model.MonitorRule;
import com.hd.lab.monitor.service.MonitorRulePolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MonitorRulePolicyTest {

    @Test
    void evaluationOnlyRunsWhenConfiguredIntervalHasElapsed() {
        MonitorRule rule = new MonitorRule();
        rule.setEvaluationIntervalSeconds(120);
        rule.setLastEvaluatedAt(LocalDateTime.of(2026, 7, 12, 10, 0));

        assertThat(MonitorRulePolicy.isDue(rule, LocalDateTime.of(2026, 7, 12, 10, 1))).isFalse();
        assertThat(MonitorRulePolicy.isDue(rule, LocalDateTime.of(2026, 7, 12, 10, 2))).isTrue();
    }

    @Test
    void resettingRuleStateClearsCountersAndLastEvaluation() {
        MonitorRule rule = new MonitorRule();
        rule.setCurrentTriggerCount(2);
        rule.setCurrentRecoverCount(1);
        rule.setLastValue(88.5);
        rule.setLastEvaluatedAt(LocalDateTime.of(2026, 7, 12, 10, 0));

        MonitorRulePolicy.resetState(rule);

        assertThat(rule.getCurrentTriggerCount()).isZero();
        assertThat(rule.getCurrentRecoverCount()).isZero();
        assertThat(rule.getLastValue()).isNull();
        assertThat(rule.getLastEvaluatedAt()).isNull();
    }
}
