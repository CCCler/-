package com.hd.lab.monitor.scheduler;

import com.hd.lab.monitor.config.MonitorProperties;
import com.hd.lab.monitor.service.MonitorSnapshotService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MonitorRetentionScheduler {
    private final MonitorProperties properties; private final MonitorSnapshotService snapshots;
    public MonitorRetentionScheduler(MonitorProperties properties, MonitorSnapshotService snapshots) { this.properties=properties; this.snapshots=snapshots; }

    @Scheduled(cron = "0 30 2 * * *")
    public void retainSnapshots() {
        if (!properties.isSchedulingEnabled()) return;
        LocalDateTime cutoff = LocalDateTime.now().minusDays(Math.max(1, properties.getRetentionDays()));
        for (int i=0;i<20 && snapshots.deleteBefore(cutoff, 5000)>0;i++) { /* bounded batches */ }
    }
}
