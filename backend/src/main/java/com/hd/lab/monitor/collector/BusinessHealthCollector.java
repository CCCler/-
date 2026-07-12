package com.hd.lab.monitor.collector;

import com.hd.lab.monitor.config.MonitorProperties;
import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Component
public class BusinessHealthCollector {
    private final JdbcTemplate jdbc;
    private final MonitorProperties properties;

    public BusinessHealthCollector(JdbcTemplate jdbc, MonitorProperties properties) { this.jdbc = jdbc; this.properties = properties; }

    public List<CollectedMetric> collect(MonitorCollectionContext context) {
        List<CollectedMetric> result = new ArrayList<>();
        Timestamp staleBefore = Timestamp.valueOf(context.collectedAt().minusSeconds(properties.getIotStaleSeconds()));
        count(result, context, "business.iot.total.count", "SELECT COUNT(*) FROM iot_device WHERE deleted=0");
        count(result, context, "business.iot.online.count", "SELECT COUNT(*) FROM iot_device WHERE deleted=0 AND status='online' AND last_seen_at IS NOT NULL AND last_seen_at>=?", staleBefore);
        count(result, context, "business.iot.offline.count", "SELECT COUNT(*) FROM iot_device WHERE deleted=0 AND (status<>'online' OR last_seen_at IS NULL OR last_seen_at<?)", staleBefore);
        count(result, context, "business.environment.alarm.count", "SELECT COUNT(*) FROM sensor_reading WHERE alarm_flag=1 AND collected_at>=?", Timestamp.valueOf(context.collectedAt().minusHours(1)));
        count(result, context, "business.safety.open.count", "SELECT COUNT(*) FROM safety_event WHERE deleted=0 AND status<>'closed'");
        count(result, context, "business.maintenance.pending.count", "SELECT COUNT(*) FROM maintenance_order WHERE deleted=0 AND status='pending'");
        count(result, context, "business.maintenance.processing.count", "SELECT COUNT(*) FROM maintenance_order WHERE deleted=0 AND status='processing'");
        count(result, context, "business.borrow.overdue.candidate.count", "SELECT COUNT(*) FROM equipment_borrow WHERE deleted=0 AND status='approved' AND end_time<=? AND return_time IS NULL", Timestamp.valueOf(context.collectedAt()));
        count(result, context, "business.backup.recorded.count", "SELECT COUNT(*) FROM backup_record WHERE status='recorded'");
        count(result, context, "business.backup.success.count", "SELECT COUNT(*) FROM backup_record WHERE status='success'");
        count(result, context, "business.backup.failed.count", "SELECT COUNT(*) FROM backup_record WHERE status='failed'");
        equipment(result, context);
        return result;
    }

    private void equipment(List<CollectedMetric> result, MonitorCollectionContext context) {
        List<java.util.Map<String,Object>> rows = jdbc.queryForList("""
            SELECT effective_status, COUNT(*) metric_count FROM (
              SELECT CASE WHEN e.status IN ('maintenance','scrapped') THEN e.status
                WHEN EXISTS (SELECT 1 FROM equipment_borrow b WHERE b.deleted=0 AND b.equipment_id=e.id AND b.status='approved' AND b.start_time<=? AND b.end_time>?) THEN 'borrowed'
                WHEN e.status='available' THEN 'available' ELSE 'other' END effective_status
              FROM lab_equipment e WHERE e.deleted=0
            ) states GROUP BY effective_status
            """, Timestamp.valueOf(context.collectedAt()), Timestamp.valueOf(context.collectedAt()));
        for (String status : List.of("available", "borrowed", "maintenance", "scrapped", "other")) {
            long value = rows.stream().filter(row -> status.equals(String.valueOf(row.get("effective_status"))))
                .mapToLong(row -> ((Number) row.get("metric_count")).longValue()).findFirst().orElse(0);
            result.add(CollectedMetric.numeric(context, "business", "business.equipment.status.count", value, "count", "equipment-status", status, true));
        }
    }

    private void count(List<CollectedMetric> result, MonitorCollectionContext context, String code, String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        result.add(CollectedMetric.numeric(context, "business", code, value == null ? 0 : value, "count", "application", "current", true));
    }
}
