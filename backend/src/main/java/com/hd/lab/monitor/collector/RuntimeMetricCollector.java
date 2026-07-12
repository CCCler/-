package com.hd.lab.monitor.collector;

import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;

public class RuntimeMetricCollector {
    public List<CollectedMetric> collect(MonitorCollectionContext context) {
        List<CollectedMetric> metrics = new ArrayList<>();
        var memory = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap = memory.getHeapMemoryUsage();
        MemoryUsage nonHeap = memory.getNonHeapMemoryUsage();
        add(metrics, context, "jvm", "jvm.heap.used.bytes", heap.getUsed(), "bytes", true);
        add(metrics, context, "jvm", "jvm.heap.max.bytes", heap.getMax(), "bytes", heap.getMax() > 0);
        if (heap.getMax() > 0) add(metrics, context, "jvm", "jvm.heap.usage.percent", heap.getUsed() * 100.0 / heap.getMax(), "%", true);
        add(metrics, context, "jvm", "jvm.nonheap.used.bytes", nonHeap.getUsed(), "bytes", true);
        add(metrics, context, "jvm", "jvm.nonheap.committed.bytes", nonHeap.getCommitted(), "bytes", true);

        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        add(metrics, context, "jvm", "jvm.thread.live.count", threads.getThreadCount(), "threads", true);
        add(metrics, context, "jvm", "jvm.thread.peak.count", threads.getPeakThreadCount(), "threads", true);
        add(metrics, context, "jvm", "jvm.thread.daemon.count", threads.getDaemonThreadCount(), "threads", true);
        long[] deadlocked = threads.findDeadlockedThreads();
        add(metrics, context, "jvm", "jvm.thread.deadlocked.count", deadlocked == null ? 0 : deadlocked.length, "threads", deadlocked == null);

        long gcCount = 0, gcTime = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (bean.getCollectionCount() >= 0) gcCount += bean.getCollectionCount();
            if (bean.getCollectionTime() >= 0) gcTime += bean.getCollectionTime();
        }
        add(metrics, context, "jvm", "jvm.gc.collection.count", gcCount, "count", true);
        add(metrics, context, "jvm", "jvm.gc.collection.time.ms", gcTime, "ms", true);
        add(metrics, context, "system", "process.uptime.ms", ManagementFactory.getRuntimeMXBean().getUptime(), "ms", true);
        add(metrics, context, "system", "system.processors.count", ManagementFactory.getOperatingSystemMXBean().getAvailableProcessors(), "count", true);

        java.lang.management.OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
        if (os instanceof com.sun.management.OperatingSystemMXBean extended) {
            addIfKnown(metrics, context, "system.cpu.usage.percent", extended.getCpuLoad(), "%");
            addIfKnown(metrics, context, "process.cpu.usage.percent", extended.getProcessCpuLoad(), "%");
            long total = extended.getTotalMemorySize();
            long free = extended.getFreeMemorySize();
            if (total > 0) {
                add(metrics, context, "system", "system.memory.total.bytes", total, "bytes", true);
                add(metrics, context, "system", "system.memory.free.bytes", free, "bytes", true);
                add(metrics, context, "system", "system.memory.used.bytes", total - free, "bytes", true);
                add(metrics, context, "system", "system.memory.usage.percent", (total - free) * 100.0 / total, "%", true);
            }
        }
        if (os.getSystemLoadAverage() >= 0) add(metrics, context, "system", "system.load.average", os.getSystemLoadAverage(), "load", true);
        return metrics;
    }

    private void addIfKnown(List<CollectedMetric> metrics, MonitorCollectionContext context, String code, double ratio, String unit) {
        if (ratio >= 0) add(metrics, context, "system", code, ratio * 100.0, unit, true);
    }

    private void add(List<CollectedMetric> metrics, MonitorCollectionContext context, String category, String code,
                     double value, String unit, Boolean healthy) {
        metrics.add(CollectedMetric.numeric(context, category, code, value, unit, "application", "current", healthy));
    }
}
