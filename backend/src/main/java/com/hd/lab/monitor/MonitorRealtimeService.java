package com.hd.lab.monitor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitorRealtimeService {
    private final JdbcTemplate db;

    public MonitorRealtimeService(JdbcTemplate db) { this.db = db; }

    public Map<String, Object> overview(Long laboratoryId, String metricCode, String deviceStatus,
                                        LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime end = endTime == null ? LocalDateTime.now() : endTime;
        LocalDateTime start = startTime == null ? end.minusHours(24) : startTime;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary(laboratoryId));
        result.put("laboratories", db.queryForList("SELECT id,room_code,name,location FROM lab_room WHERE deleted=0 ORDER BY room_code"));
        result.put("metrics", db.queryForList("SELECT metric_code,metric_name,metric_unit FROM monitor_metric WHERE status='ENABLED' ORDER BY metric_code"));
        result.put("environment", Map.of(
                "items", environmentItems(laboratoryId, metricCode),
                "trend", db.queryForList("SELECT DATE_FORMAT(h.collect_time,'%Y-%m-%d %H:00') label,ROUND(AVG(h.metric_value),2) value FROM monitor_history_data h WHERE (? IS NULL OR h.laboratory_id=?) AND (? IS NULL OR h.metric_code=?) AND h.collect_time BETWEEN ? AND ? GROUP BY DATE_FORMAT(h.collect_time,'%Y-%m-%d %H:00'),h.metric_code ORDER BY label", laboratoryId, laboratoryId, metricCode, metricCode, start, end)));
        result.put("devices", Map.of(
                "items", deviceItems(laboratoryId, deviceStatus),
                "trend", db.queryForList("SELECT DATE_FORMAT(start_time,'%Y-%m-%d %H:00') label,COUNT(*) value FROM device_runtime_record WHERE (? IS NULL OR laboratory_id=?) AND start_time BETWEEN ? AND ? GROUP BY DATE_FORMAT(start_time,'%Y-%m-%d %H:00') ORDER BY label", laboratoryId, laboratoryId, start, end)));
        result.put("efficiency", efficiency(laboratoryId, start, end));
        result.put("abnormal", Map.of("items", abnormal(laboratoryId)));
        result.put("updateTime", LocalDateTime.now());
        return result;
    }

    private Map<String, Object> summary(Long lab) {
        return db.queryForMap("SELECT " +
                "(SELECT COUNT(*) FROM lab_room r WHERE r.deleted=0 AND (? IS NULL OR r.id=?)) laboratoryTotal," +
                "(SELECT COUNT(*) FROM lab_room r WHERE r.deleted=0 AND r.open_status='open' AND NOT EXISTS(SELECT 1 FROM alarm_event a WHERE a.laboratory_id=r.id AND a.status IN('PENDING','CONFIRMED','PROCESSING')) AND (? IS NULL OR r.id=?)) normalLaboratoryCount," +
                "(SELECT COUNT(DISTINCT a.laboratory_id) FROM alarm_event a WHERE a.status IN('PENDING','CONFIRMED','PROCESSING') AND (? IS NULL OR a.laboratory_id=?)) abnormalLaboratoryCount," +
                "(SELECT COUNT(*) FROM iot_device d WHERE d.deleted=0 AND d.status='online' AND (? IS NULL OR d.room_id=?)) onlineDeviceCount," +
                "(SELECT COUNT(DISTINCT r.device_id) FROM device_runtime_record r WHERE r.end_time IS NULL AND r.runtime_status='RUNNING' AND (? IS NULL OR r.laboratory_id=?)) runningDeviceCount," +
                "(SELECT COUNT(*) FROM lab_equipment e WHERE e.deleted=0 AND e.status IN('fault','FAULT') AND (? IS NULL OR e.room_id=?)) faultDeviceCount," +
                "(SELECT COUNT(*) FROM alarm_event a WHERE a.status IN('PENDING','CONFIRMED','PROCESSING') AND (? IS NULL OR a.laboratory_id=?)) openAlarmCount",
                lab,lab,lab,lab,lab,lab,lab,lab,lab,lab,lab,lab,lab,lab);
    }

    private List<Map<String, Object>> environmentItems(Long lab, String metric) {
        return db.queryForList("SELECT r.id laboratory_id,r.room_code,r.name laboratory_name,p.point_code,p.point_name,m.metric_code,m.metric_name,m.metric_unit,d.metric_value,CASE WHEN p.last_report_time IS NULL THEN'INVALID' WHEN p.last_report_time<DATE_SUB(NOW(),INTERVAL p.offline_timeout SECOND)THEN'OFFLINE' WHEN d.data_status='ABNORMAL'THEN'ALARM' ELSE COALESCE(d.data_status,'INVALID')END data_status,p.last_report_time,(SELECT COUNT(*)FROM alarm_event a WHERE a.laboratory_id=r.id AND a.metric_code=m.metric_code AND a.status IN('PENDING','CONFIRMED','PROCESSING')) alarm_count FROM monitor_point p JOIN lab_room r ON r.id=p.laboratory_id JOIN monitor_metric m ON m.id=p.metric_id LEFT JOIN monitor_realtime_data d ON d.point_id=p.id AND d.metric_code=m.metric_code WHERE p.status='ENABLED' AND r.deleted=0 AND(? IS NULL OR r.id=?)AND(? IS NULL OR m.metric_code=?)ORDER BY r.room_code,m.metric_code LIMIT 100", lab, lab, metric, metric);
    }

    private List<Map<String, Object>> deviceItems(Long lab, String status) {
        return db.queryForList("SELECT e.id,e.asset_no,e.name device_name,r.name laboratory_name,e.status asset_status,COALESCE(x.runtime_status,'IDLE')runtime_status,h.health_score,COALESCE(t.today_seconds,0)today_runtime_seconds,x.start_time last_runtime_time,(SELECT COUNT(*)FROM alarm_event a WHERE a.device_id=e.id AND a.status IN('PENDING','CONFIRMED','PROCESSING'))alarm_count FROM lab_equipment e JOIN lab_room r ON r.id=e.room_id LEFT JOIN device_runtime_record x ON x.id=(SELECT x2.id FROM device_runtime_record x2 WHERE x2.device_id=e.id ORDER BY x2.start_time DESC LIMIT 1)LEFT JOIN device_health_snapshot h ON h.id=(SELECT h2.id FROM device_health_snapshot h2 WHERE h2.device_id=e.id ORDER BY h2.record_date DESC LIMIT 1)LEFT JOIN(SELECT device_id,SUM(COALESCE(duration_seconds,TIMESTAMPDIFF(SECOND,start_time,NOW())))today_seconds FROM device_runtime_record WHERE DATE(start_time)=CURRENT_DATE GROUP BY device_id)t ON t.device_id=e.id WHERE e.deleted=0 AND(? IS NULL OR e.room_id=?)AND(? IS NULL OR COALESCE(x.runtime_status,e.status)=?)ORDER BY alarm_count DESC,e.asset_no LIMIT 100", lab, lab, status, status);
    }

    private Map<String, Object> efficiency(Long lab, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.putAll(db.queryForMap("SELECT ROUND(COALESCE(AVG(room_rate),0),2)laboratoryAverage,ROUND(COALESCE((SELECT SUM(COALESCE(duration_seconds,TIMESTAMPDIFF(SECOND,start_time,NOW())))/(?*24*3600)*100 FROM device_runtime_record WHERE start_time BETWEEN ? AND ? AND(? IS NULL OR laboratory_id=?)),0),2)deviceAverage,ROUND(COALESCE(SUM(status IN('completed','in_use'))/NULLIF(COUNT(*),0)*100,0),2)reservationFulfillmentRate FROM(SELECT r.id,LEAST(100,COALESCE(SUM(TIMESTAMPDIFF(SECOND,x.start_time,x.end_time)),0)/(?*24*3600)*100)room_rate FROM lab_room r LEFT JOIN room_reservation x ON x.room_id=r.id AND x.start_time BETWEEN ? AND ? AND x.status IN('approved','completed','in_use')WHERE r.deleted=0 AND(? IS NULL OR r.id=?)GROUP BY r.id)q LEFT JOIN room_reservation z ON z.room_id=q.id AND z.start_time BETWEEN ? AND ?", Math.max(1, java.time.Duration.between(start,end).toDays()), start,end,lab,lab,Math.max(1, java.time.Duration.between(start,end).toDays()),start,end,lab,lab,start,end));
        result.put("laboratoryRanking", db.queryForList("SELECT r.id,r.name,ROUND(LEAST(100,COALESCE(SUM(TIMESTAMPDIFF(SECOND,x.start_time,x.end_time)),0)/(?*24*3600)*100),2)value FROM lab_room r LEFT JOIN room_reservation x ON x.room_id=r.id AND x.start_time BETWEEN ? AND ? AND x.status IN('approved','completed','in_use')WHERE r.deleted=0 AND(? IS NULL OR r.id=?)GROUP BY r.id,r.name ORDER BY value DESC LIMIT 10", Math.max(1,java.time.Duration.between(start,end).toDays()),start,end,lab,lab));
        result.put("deviceRanking", db.queryForList("SELECT e.id,e.name,ROUND(COALESCE(SUM(COALESCE(x.duration_seconds,TIMESTAMPDIFF(SECOND,x.start_time,NOW()))),0)/(?*24*3600)*100,2)value FROM lab_equipment e LEFT JOIN device_runtime_record x ON x.device_id=e.id AND x.start_time BETWEEN ? AND ? WHERE e.deleted=0 AND(? IS NULL OR e.room_id=?)GROUP BY e.id,e.name ORDER BY value DESC LIMIT 10",Math.max(1,java.time.Duration.between(start,end).toDays()),start,end,lab,lab));
        return result;
    }

    private List<Map<String, Object>> abnormal(Long lab) {
        return db.queryForList("SELECT a.id,'ALARM' abnormal_type,a.alarm_title source_name,r.name laboratory_name,a.status,a.last_alarm_time occurred_time,a.alarm_level FROM alarm_event a LEFT JOIN lab_room r ON r.id=a.laboratory_id WHERE a.status IN('PENDING','CONFIRMED','PROCESSING')AND(? IS NULL OR a.laboratory_id=?)ORDER BY a.alarm_level DESC,a.last_alarm_time DESC LIMIT 20",lab,lab);
    }
}
