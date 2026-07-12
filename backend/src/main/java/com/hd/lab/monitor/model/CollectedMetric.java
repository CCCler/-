package com.hd.lab.monitor.model;

import java.time.LocalDateTime;

public record CollectedMetric(String snapshotBatchNo, String nodeKey, String category, String metricCode,
                              Double metricValue, String metricText, String unit, String dimensionType,
                              String dimensionKey, Boolean healthy, LocalDateTime collectedAt) {
    public static CollectedMetric numeric(MonitorCollectionContext context, String category, String code,
                                          double value, String unit, String dimensionType, String dimensionKey,
                                          Boolean healthy) {
        return new CollectedMetric(context.snapshotBatchNo(), context.nodeKey(), category, code, value, null,
            unit, dimensionType, dimensionKey, healthy, context.collectedAt());
    }

    public static CollectedMetric status(MonitorCollectionContext context, String category, String code,
                                         String value, String dimensionType, String dimensionKey, Boolean healthy) {
        return new CollectedMetric(context.snapshotBatchNo(), context.nodeKey(), category, code, null, value,
            null, dimensionType, dimensionKey, healthy, context.collectedAt());
    }
}
