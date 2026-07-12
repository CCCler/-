package com.hd.lab.monitor.service;

import com.hd.lab.monitor.collector.BusinessHealthCollector;
import com.hd.lab.monitor.collector.DatabasePoolMetricCollector;
import com.hd.lab.monitor.collector.RuntimeMetricCollector;
import com.hd.lab.monitor.config.MonitorProperties;
import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;
import com.hd.lab.monitor.model.MonitorCollectionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class MonitorCollectionService {
    private static final Logger log = LoggerFactory.getLogger(MonitorCollectionService.class);
    private final MonitorProperties properties;
    private final RuntimeMetricCollector runtime = new RuntimeMetricCollector();
    private final DatabasePoolMetricCollector database;
    private final BusinessHealthCollector business;

    public MonitorCollectionService(MonitorProperties properties, DatabasePoolMetricCollector database, BusinessHealthCollector business) {
        this.properties = properties; this.database = database; this.business = business;
    }

    public MonitorCollectionResult collect() {
        long started = System.nanoTime();
        LocalDateTime collectedAt = LocalDateTime.now();
        String nodeKey;
        List<String> errors = new ArrayList<>();
        try { nodeKey = properties.requiredNodeKey(); }
        catch (IllegalStateException ex) { nodeKey = "UNCONFIGURED"; errors.add(ex.getMessage()); }
        MonitorCollectionContext context = new MonitorCollectionContext("MON-" + UUID.randomUUID(), nodeKey, collectedAt);
        List<CollectedMetric> metrics = new ArrayList<>();
        collect(metrics, errors, "runtime", () -> runtime.collect(context));
        collect(metrics, errors, "database", () -> database.collect(context));
        collect(metrics, errors, "business", () -> business.collect(context));
        long duration = Math.max(1, (System.nanoTime() - started) / 1_000_000);
        metrics.add(CollectedMetric.numeric(context, "monitor", "monitor.collection.partial", errors.isEmpty() ? 0 : 1, "boolean", "application", "current", errors.isEmpty()));
        metrics.add(CollectedMetric.numeric(context, "monitor", "monitor.collection.error.count", errors.size(), "count", "application", "current", errors.isEmpty()));
        metrics.add(CollectedMetric.numeric(context, "monitor", "monitor.collection.duration.ms", duration, "ms", "application", "current", true));
        int businessMetricCount = metrics.size();
        metrics.add(CollectedMetric.numeric(context, "monitor", "monitor.collection.metric.count", businessMetricCount, "count", "application", "current", true));
        List<CollectedMetric> unique = MonitorCollectionPolicy.unique(metrics);
        return new MonitorCollectionResult(context.snapshotBatchNo(), nodeKey, collectedAt, duration, !errors.isEmpty(), List.copyOf(errors), unique);
    }

    private void collect(List<CollectedMetric> target, List<String> errors, String name, Supplier<List<CollectedMetric>> collector) {
        try { target.addAll(collector.get()); }
        catch (RuntimeException ex) { errors.add(name + ": " + ex.getMessage()); log.error("Monitor collector {} failed", name, ex); }
    }
}
