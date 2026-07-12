package com.hd.lab.monitor.scheduler;

import com.hd.lab.monitor.config.MonitorProperties;
import com.hd.lab.monitor.model.MonitorCollectionResult;
import com.hd.lab.monitor.service.MonitorAlertEvaluationService;
import com.hd.lab.monitor.service.MonitorCollectionService;
import com.hd.lab.monitor.service.MonitorSnapshotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MonitorSnapshotScheduler {
    private static final Logger log = LoggerFactory.getLogger(MonitorSnapshotScheduler.class);
    private final AtomicBoolean running = new AtomicBoolean();
    private final MonitorProperties properties;
    private final MonitorCollectionService collection;
    private final MonitorSnapshotService snapshots;
    private final MonitorAlertEvaluationService alerts;

    public MonitorSnapshotScheduler(MonitorProperties properties, MonitorCollectionService collection,
                                    MonitorSnapshotService snapshots, MonitorAlertEvaluationService alerts) {
        this.properties=properties; this.collection=collection; this.snapshots=snapshots; this.alerts=alerts;
    }

    @Scheduled(fixedDelay = 60000)
    public void collectMinuteSnapshot() {
        if (!properties.isSchedulingEnabled() || !running.compareAndSet(false, true)) return;
        try {
            properties.requiredNodeKey();
            MonitorCollectionResult result = collection.collect();
            snapshots.batchInsert(result.metrics());
            alerts.evaluate(result);
        } catch (RuntimeException ex) { log.error("Monitor snapshot batch failed", ex); }
        finally { running.set(false); }
    }
}
