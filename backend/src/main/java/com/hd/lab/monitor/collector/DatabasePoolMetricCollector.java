package com.hd.lab.monitor.collector;

import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;
import com.hd.lab.monitor.service.MonitorCollectionPolicy;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

@Component
public class DatabasePoolMetricCollector {
    private static final Logger log = LoggerFactory.getLogger(DatabasePoolMetricCollector.class);
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    public DatabasePoolMetricCollector(DataSource dataSource, JdbcTemplate jdbc) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
    }

    public List<CollectedMetric> collect(MonitorCollectionContext context) {
        List<CollectedMetric> metrics = new ArrayList<>();
        long started = System.nanoTime();
        boolean pingHealthy;
        try {
            Integer result = jdbc.queryForObject("SELECT 1", Integer.class);
            pingHealthy = result != null;
            metrics.add(CollectedMetric.numeric(context, "database", "database.ping.success", result != null ? 1 : 0,
                "boolean", "application", "current", result != null));
        } catch (RuntimeException ex) {
            pingHealthy = false;
            log.error("Database monitor ping failed; alert persistence to the same database is unavailable", ex);
            metrics.add(CollectedMetric.numeric(context, "database", "database.ping.success", 0,
                "boolean", "application", "current", false));
        }
        metrics.add(CollectedMetric.numeric(context, "database", "database.ping.cost.ms",
            Math.max(1, (System.nanoTime() - started) / 1_000_000.0), "ms", "application", "current", pingHealthy));

        HikariDataSource hikari = unwrapHikari(dataSource);
        if (hikari == null || hikari.getHikariPoolMXBean() == null) {
            metrics.add(CollectedMetric.status(context, "datasource", "datasource.pool.available", "false", "pool", "primary", false));
            return metrics;
        }
        HikariPoolMXBean pool = hikari.getHikariPoolMXBean();
        int active = pool.getActiveConnections();
        int max = hikari.getMaximumPoolSize();
        add(metrics, context, "datasource.connections.active", active, "count");
        add(metrics, context, "datasource.connections.idle", pool.getIdleConnections(), "count");
        add(metrics, context, "datasource.connections.total", pool.getTotalConnections(), "count");
        add(metrics, context, "datasource.connections.max", max, "count");
        add(metrics, context, "datasource.connections.awaiting", pool.getThreadsAwaitingConnection(), "count");
        Double usage = MonitorCollectionPolicy.capacityUsagePercent(active, max);
        if (usage != null) add(metrics, context, "datasource.connections.capacity.usage.percent", usage, "%");
        metrics.add(CollectedMetric.status(context, "datasource", "datasource.pool.available", "true", "pool", "primary", true));
        return metrics;
    }

    private HikariDataSource unwrapHikari(DataSource source) {
        if (source instanceof HikariDataSource hikari) return hikari;
        try { return source.unwrap(HikariDataSource.class); } catch (Exception ignored) { return null; }
    }

    private void add(List<CollectedMetric> metrics, MonitorCollectionContext context, String code, double value, String unit) {
        metrics.add(CollectedMetric.numeric(context, "datasource", code, value, unit, "pool", "primary", true));
    }
}
