package com.hd.lab.monitor.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Explainable weighted-risk helper; it performs no model or external AI call. */
public class HealthPredictor {
    public BigDecimal probability(int faults, int alarms, int healthDecline, int overdue) {
        double value = faults * 0.15 + alarms * 0.08 + healthDecline * 0.025 + overdue * 0.20;
        return BigDecimal.valueOf(Math.min(1, value)).setScale(4, RoundingMode.HALF_UP);
    }

    public String level(BigDecimal probability) {
        double value = probability.doubleValue();
        return value >= 0.8 ? "CRITICAL" : value >= 0.5 ? "HIGH" : value >= 0.25 ? "MEDIUM" : "LOW";
    }
}
