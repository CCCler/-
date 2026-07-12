package com.hd.lab.monitor.model;

import java.time.LocalDateTime;

public class MonitorRule {
    private int evaluationIntervalSeconds = 60;
    private int currentTriggerCount;
    private int currentRecoverCount;
    private Double lastValue;
    private LocalDateTime lastEvaluatedAt;

    public int getEvaluationIntervalSeconds() { return evaluationIntervalSeconds; }
    public void setEvaluationIntervalSeconds(int value) { this.evaluationIntervalSeconds = value; }
    public int getCurrentTriggerCount() { return currentTriggerCount; }
    public void setCurrentTriggerCount(int value) { this.currentTriggerCount = value; }
    public int getCurrentRecoverCount() { return currentRecoverCount; }
    public void setCurrentRecoverCount(int value) { this.currentRecoverCount = value; }
    public Double getLastValue() { return lastValue; }
    public void setLastValue(Double value) { this.lastValue = value; }
    public LocalDateTime getLastEvaluatedAt() { return lastEvaluatedAt; }
    public void setLastEvaluatedAt(LocalDateTime value) { this.lastEvaluatedAt = value; }
}
