package com.hd.lab.monitor.service;

import com.hd.lab.monitor.model.CollectedMetric;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MonitorCollectionPolicy {
    private MonitorCollectionPolicy() {}

    public static Double capacityUsagePercent(int active, int maximumPoolSize) {
        return maximumPoolSize <= 0 ? null : active * 100.0 / maximumPoolSize;
    }

    public static List<CollectedMetric> unique(List<CollectedMetric> metrics) {
        Map<String, CollectedMetric> unique = new LinkedHashMap<>();
        for (CollectedMetric metric : metrics) {
            String key = metric.metricCode() + '\u0000' + metric.dimensionType() + '\u0000' + metric.dimensionKey();
            if (unique.putIfAbsent(key, metric) != null) throw new IllegalArgumentException("duplicate monitor metric: " + key);
        }
        return List.copyOf(unique.values());
    }
}
