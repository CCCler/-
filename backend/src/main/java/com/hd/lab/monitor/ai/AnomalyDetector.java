package com.hd.lab.monitor.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Pure statistical helper retained by the rule-analysis module. */
public class AnomalyDetector {
    public record Result(BigDecimal score, String level, String reason) {}

    public Result zScore(List<BigDecimal> history, BigDecimal current) {
        if (history == null || history.size() < 2) return new Result(BigDecimal.ZERO, "LOW", "历史样本不足");
        double mean = history.stream().mapToDouble(BigDecimal::doubleValue).average().orElse(0);
        double variance = history.stream().mapToDouble(v -> Math.pow(v.doubleValue() - mean, 2)).average().orElse(0);
        double deviation = Math.sqrt(variance);
        double score = deviation == 0 ? (current.doubleValue() == mean ? 0 : 10) : Math.abs(current.doubleValue() - mean) / deviation;
        String level = score >= 3 ? "CRITICAL" : score >= 2 ? "HIGH" : score >= 1 ? "MEDIUM" : "LOW";
        BigDecimal value = BigDecimal.valueOf(score).setScale(4, RoundingMode.HALF_UP);
        return new Result(value, level, "当前值偏离历史均值 " + value + " 个标准差");
    }
}
