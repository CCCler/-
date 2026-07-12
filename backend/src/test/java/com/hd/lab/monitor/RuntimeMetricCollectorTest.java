package com.hd.lab.monitor;

import com.hd.lab.monitor.collector.RuntimeMetricCollector;
import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuntimeMetricCollectorTest {
    @Test
    void collectsCurrentProcessJvmAndNodeMetricsWithContextTimestamp() {
        MonitorCollectionContext context = new MonitorCollectionContext("b1", "node-a", LocalDateTime.of(2026, 7, 12, 12, 0));

        List<CollectedMetric> metrics = new RuntimeMetricCollector().collect(context);

        assertThat(metrics).extracting(CollectedMetric::metricCode)
            .contains("jvm.heap.used.bytes", "jvm.thread.live.count", "jvm.gc.collection.count", "process.uptime.ms");
        assertThat(metrics).allSatisfy(metric -> {
            assertThat(metric.nodeKey()).isEqualTo("node-a");
            assertThat(metric.collectedAt()).isEqualTo(context.collectedAt());
        });
    }
}
