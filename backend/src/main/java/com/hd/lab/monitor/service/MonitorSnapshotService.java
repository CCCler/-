package com.hd.lab.monitor.service;

import com.hd.lab.monitor.model.CollectedMetric;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;

@Service
public class MonitorSnapshotService {
    private final JdbcTemplate jdbc;
    public MonitorSnapshotService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public void batchInsert(List<CollectedMetric> metrics) {
        jdbc.batchUpdate("""
            INSERT INTO system_monitor_snapshot
            (snapshot_batch_no,node_key,category,metric_code,metric_value,metric_text,unit,dimension_type,dimension_key,healthy,collected_at)
            VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """, metrics, 500, (ps, metric) -> {
            ps.setString(1, metric.snapshotBatchNo()); ps.setString(2, metric.nodeKey()); ps.setString(3, metric.category());
            ps.setString(4, metric.metricCode());
            if (metric.metricValue() == null) ps.setNull(5, java.sql.Types.DECIMAL); else ps.setDouble(5, metric.metricValue());
            ps.setString(6, metric.metricText()); ps.setString(7, metric.unit()); ps.setString(8, metric.dimensionType());
            ps.setString(9, metric.dimensionKey());
            if (metric.healthy() == null) ps.setNull(10, java.sql.Types.TINYINT); else ps.setBoolean(10, metric.healthy());
            ps.setTimestamp(11, Timestamp.valueOf(metric.collectedAt()));
        });
    }

    public List<java.util.Map<String,Object>> trend(String nodeKey, String metricCode, String dimensionKey,
                                                    java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return jdbc.queryForList("""
            SELECT collected_at AS collectedAt, metric_value AS value, metric_text AS textValue, healthy
            FROM system_monitor_snapshot
            WHERE node_key=? AND metric_code=? AND dimension_key=? AND collected_at BETWEEN ? AND ?
            ORDER BY collected_at
            LIMIT 2000
            """, nodeKey, metricCode, dimensionKey, Timestamp.valueOf(start), Timestamp.valueOf(end));
    }

    public int deleteBefore(java.time.LocalDateTime cutoff, int limit) {
        return jdbc.update("DELETE FROM system_monitor_snapshot WHERE collected_at < ? LIMIT " + Math.max(1, Math.min(limit, 5000)), Timestamp.valueOf(cutoff));
    }
}
