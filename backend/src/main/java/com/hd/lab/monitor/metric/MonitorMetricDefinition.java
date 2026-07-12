package com.hd.lab.monitor.metric;

public record MonitorMetricDefinition(String code, String name, String unit, MetricValueType valueType,
                                      MetricDimensionMode dimensionMode, boolean alertable, boolean trendable,
                                      MetricAggregation aggregation) {
    public boolean wildcardAlertAllowed() { return dimensionMode == MetricDimensionMode.AGGREGATED_SINGLE; }
}
