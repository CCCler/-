package com.hd.lab.monitor;

import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;
import com.hd.lab.monitor.service.MonitorCollectionPolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonitorCollectionPolicyTest {

    @Test
    void hikariCapacityUsesMaximumPoolSizeRatherThanCurrentTotal() {
        assertThat(MonitorCollectionPolicy.capacityUsagePercent(3, 20)).isEqualTo(15.0);
        assertThat(MonitorCollectionPolicy.capacityUsagePercent(3, 0)).isNull();
    }

    @Test
    void batchRejectsDuplicateMetricDimensionAndUsesContextTime() {
        LocalDateTime collectedAt = LocalDateTime.of(2026, 7, 12, 12, 0);
        MonitorCollectionContext context = new MonitorCollectionContext("batch-1", "node-a", collectedAt);
        CollectedMetric first = CollectedMetric.numeric(context, "jvm", "jvm.heap.usage.percent", 50.0, "%", "application", "current", true);
        CollectedMetric duplicate = CollectedMetric.numeric(context, "jvm", "jvm.heap.usage.percent", 51.0, "%", "application", "current", true);

        assertThat(first.collectedAt()).isEqualTo(collectedAt);
        assertThatThrownBy(() -> MonitorCollectionPolicy.unique(List.of(first, duplicate)))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("duplicate monitor metric");
    }
}
