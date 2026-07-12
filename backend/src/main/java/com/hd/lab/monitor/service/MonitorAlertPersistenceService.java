package com.hd.lab.monitor.service;

import com.hd.lab.monitor.support.AlertFingerprint;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class MonitorAlertPersistenceService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate requiresNew;
    public MonitorAlertPersistenceService(JdbcTemplate jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc=jdbc;
        this.requiresNew=new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void openOrUpdate(Map<String,Object> rule, String nodeKey, String metricCode, String dimensionType,
                             String dimensionKey, double value, LocalDateTime at, int triggerCount) {
        String fingerprint = AlertFingerprint.sha256(number(rule,"id"), text(rule,"rule_code"), nodeKey, metricCode, dimensionType, dimensionKey);
        try {
            requiresNew.executeWithoutResult(status -> insertNew(rule,nodeKey,metricCode,dimensionType,dimensionKey,value,at,triggerCount,fingerprint));
        } catch (DuplicateKeyException duplicate) {
            requiresNew.executeWithoutResult(status -> updateExisting(fingerprint,value,at,triggerCount));
        }
    }

    void insertNew(Map<String,Object> rule, String nodeKey, String metricCode, String dimensionType,
                          String dimensionKey, double value, LocalDateTime at, int triggerCount, String fingerprint) {
        jdbc.update("""
            INSERT INTO system_alert_event
            (alert_no,rule_id,rule_code,rule_name,node_key,metric_code,dimension_type,dimension_key,severity,status,
             trigger_value,latest_value,threshold_value,trigger_count,alert_fingerprint,open_fingerprint,first_triggered_at,last_triggered_at)
            VALUES (?,?,?,?,?,?,?,?,?,'ACTIVE',?,?,?,?,?,?,?,?)
            """, "ALT-"+UUID.randomUUID().toString().replace("-", ""), number(rule,"id"), text(rule,"rule_code"), text(rule,"rule_name"),
            nodeKey,metricCode,dimensionType,dimensionKey,text(rule,"severity"),value,value,decimal(rule,"threshold_value"),triggerCount,
            fingerprint,fingerprint,Timestamp.valueOf(at),Timestamp.valueOf(at));
    }

    void updateExisting(String fingerprint, double value, LocalDateTime at, int triggerCount) {
        var rows=jdbc.queryForList("SELECT id FROM system_alert_event WHERE open_fingerprint=? AND status IN ('ACTIVE','ACKNOWLEDGED') FOR UPDATE",fingerprint);
        if(rows.isEmpty()) throw new IllegalStateException("active alert disappeared after duplicate fingerprint");
        jdbc.update("UPDATE system_alert_event SET latest_value=?,last_triggered_at=?,trigger_count=?,updated_at=NOW() WHERE id=?",
            value,Timestamp.valueOf(at),triggerCount,rows.get(0).get("id"));
    }

    static Long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    static double decimal(Map<String,Object> row,String key){return ((Number)row.get(key)).doubleValue();}
    static String text(Map<String,Object> row,String key){return String.valueOf(row.get(key));}
}
