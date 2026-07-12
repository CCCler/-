package com.hd.lab.monitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.PropertySource;

@Component
@ConfigurationProperties(prefix = "app.monitor")
@PropertySource("classpath:application-monitor.properties")
public class MonitorProperties {
    private String nodeKey;
    private boolean schedulingEnabled;
    private int retentionDays = 30;
    private int performanceTopN = 20;
    private int iotStaleSeconds = 300;

    public String getNodeKey() { return nodeKey; }
    public void setNodeKey(String nodeKey) { this.nodeKey = nodeKey; }
    public boolean isSchedulingEnabled() { return schedulingEnabled; }
    public void setSchedulingEnabled(boolean value) { this.schedulingEnabled = value; }
    public int getRetentionDays() { return retentionDays; }
    public void setRetentionDays(int value) { this.retentionDays = value; }
    public int getPerformanceTopN() { return performanceTopN; }
    public void setPerformanceTopN(int value) { this.performanceTopN = value; }
    public int getIotStaleSeconds() { return iotStaleSeconds; }
    public void setIotStaleSeconds(int value) { this.iotStaleSeconds = value; }

    public String requiredNodeKey() {
        if (nodeKey == null || nodeKey.isBlank()) throw new IllegalStateException("app.monitor.node-key must be configured");
        return nodeKey.trim();
    }
}
