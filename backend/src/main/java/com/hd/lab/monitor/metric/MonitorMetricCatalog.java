package com.hd.lab.monitor.metric;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MonitorMetricCatalog {
    private static final Map<String, MonitorMetricDefinition> DEFINITIONS = new LinkedHashMap<>();

    static {
        register("datasource.connections.capacity.usage.percent", "连接池容量使用率", "%", MetricValueType.DECIMAL, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.AVG_MAX);
        register("jvm.gc.collection.count", "GC累计次数", "count", MetricValueType.INTEGER, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.DELTA);
        register("monitor.collection.error.count", "采集错误数", "count", MetricValueType.INTEGER, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.SUM);
        register("database.ping.success", "数据库探测", "boolean", MetricValueType.BOOLEAN, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.LAST);
        register("jvm.heap.usage.percent", "JVM堆使用率", "%", MetricValueType.DECIMAL, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.AVG_MAX);
        register("operation.performance.average.ms", "关键业务操作平均耗时", "ms", MetricValueType.DECIMAL, MetricDimensionMode.EXACT_DIMENSION, true, MetricAggregation.AVG_MAX);
        for (String code : new String[]{"system.cpu.usage.percent","process.cpu.usage.percent","system.memory.usage.percent"})
            register(code, code, "%", MetricValueType.DECIMAL, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.AVG_MAX);
        for (String code : new String[]{"database.ping.cost.ms","monitor.collection.duration.ms"})
            register(code, code, "ms", MetricValueType.DECIMAL, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.AVG_MAX);
        for (String code : new String[]{"datasource.connections.active","datasource.connections.idle","datasource.connections.total","datasource.connections.max","datasource.connections.awaiting",
            "jvm.thread.live.count","jvm.thread.peak.count","jvm.thread.deadlocked.count"})
            register(code, code, "count", MetricValueType.INTEGER, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.MAX);
        for (String code : new String[]{"jvm.gc.collection.time.ms"})
            register(code, code, "ms", MetricValueType.INTEGER, MetricDimensionMode.AGGREGATED_SINGLE, true, MetricAggregation.DELTA);
        for (String code : new String[]{"business.iot.total.count","business.iot.online.count","business.iot.offline.count","business.environment.alarm.count",
            "business.safety.open.count","business.maintenance.pending.count","business.maintenance.processing.count","business.borrow.overdue.candidate.count",
            "business.backup.recorded.count","business.backup.success.count","business.backup.failed.count","monitor.collection.metric.count"})
            register(code, code, "count", MetricValueType.INTEGER, MetricDimensionMode.AGGREGATED_SINGLE, !code.contains("overdue.candidate"), MetricAggregation.SUM);
    }

    private MonitorMetricCatalog() {}

    private static void register(String code, String name, String unit, MetricValueType valueType,
                                 MetricDimensionMode dimensionMode, boolean alertable, MetricAggregation aggregation) {
        DEFINITIONS.put(code, new MonitorMetricDefinition(code, name, unit, valueType, dimensionMode, alertable, true, aggregation));
    }

    public static MonitorMetricDefinition require(String code) {
        MonitorMetricDefinition definition = DEFINITIONS.get(code);
        if (definition == null) throw new IllegalArgumentException("unknown monitor metric: " + code);
        return definition;
    }

    public static Map<String, MonitorMetricDefinition> definitions() { return Map.copyOf(DEFINITIONS); }
}
