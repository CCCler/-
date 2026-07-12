package com.hd.lab.monitor;

import com.hd.lab.monitor.metric.MetricAggregation;
import com.hd.lab.monitor.metric.MetricDimensionMode;
import com.hd.lab.monitor.metric.MonitorMetricCatalog;
import com.hd.lab.monitor.support.AlertFingerprint;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MonitorCoreContractTest {

    @Test
    void fingerprintIsStableSha256AndIncludesNodeAndDimension() {
        String first = AlertFingerprint.sha256(7L, "heap-high", "node-a", "jvm.heap.usage.percent", "application", "current");
        String same = AlertFingerprint.sha256(7L, "heap-high", "node-a", "jvm.heap.usage.percent", "application", "current");
        String otherNode = AlertFingerprint.sha256(7L, "heap-high", "node-b", "jvm.heap.usage.percent", "application", "current");

        assertThat(first).hasSize(64).matches("[0-9a-f]{64}").isEqualTo(same).isNotEqualTo(otherNode);
    }

    @Test
    void metricCatalogUsesCapacityAndMetricSpecificAggregations() {
        assertThat(MonitorMetricCatalog.require("datasource.connections.capacity.usage.percent").aggregation())
            .isEqualTo(MetricAggregation.AVG_MAX);
        assertThat(MonitorMetricCatalog.require("jvm.gc.collection.count").aggregation())
            .isEqualTo(MetricAggregation.DELTA);
        assertThat(MonitorMetricCatalog.require("monitor.collection.error.count").aggregation())
            .isEqualTo(MetricAggregation.SUM);
        assertThat(MonitorMetricCatalog.require("database.ping.success").aggregation())
            .isEqualTo(MetricAggregation.LAST);
    }

    @Test
    void wildcardAlertsAreOnlyAllowedForSingleAggregatedMetrics() {
        assertThat(MonitorMetricCatalog.require("jvm.heap.usage.percent").dimensionMode())
            .isEqualTo(MetricDimensionMode.AGGREGATED_SINGLE);
        assertThat(MonitorMetricCatalog.require("operation.performance.average.ms").dimensionMode())
            .isEqualTo(MetricDimensionMode.EXACT_DIMENSION);
    }
}
