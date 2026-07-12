package com.hd.lab.monitor.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class MonitorAlertService {
    private final JdbcTemplate jdbc;
    public MonitorAlertService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public List<Map<String,Object>> list(String status){return jdbc.queryForList("""
        SELECT id,alert_no AS alertNo,rule_name AS ruleName,node_key AS nodeKey,metric_code AS metricCode,
          dimension_type AS dimensionType,dimension_key AS dimensionKey,severity,status,trigger_value AS triggerValue,
          latest_value AS latestValue,threshold_value AS thresholdValue,first_triggered_at AS firstTriggeredAt,
          last_triggered_at AS lastTriggeredAt,acknowledged_at AS acknowledgedAt,recovered_at AS recoveredAt,
          recovery_reason AS recoveryReason,recovery_remark AS recoveryRemark
        FROM system_alert_event WHERE (? IS NULL OR ?='' OR status=?) ORDER BY first_triggered_at DESC LIMIT 200
        """,status,status,status);}
    public Map<String,Object> detail(Long id){List<Map<String,Object>> rows=jdbc.queryForList("SELECT * FROM system_alert_event WHERE id=?",id);if(rows.isEmpty())throw new BusinessException(ErrorCode.BAD_REQUEST,"告警不存在");return rows.get(0);}
    @Transactional public void acknowledge(Long id,String remark,Long userId){int rows=jdbc.update("UPDATE system_alert_event SET status='ACKNOWLEDGED',acknowledged_at=NOW(3),acknowledged_by=?,acknowledge_remark=?,updated_at=NOW() WHERE id=? AND status='ACTIVE'",userId,remark,id);if(rows==0)throw new BusinessException(ErrorCode.BAD_REQUEST,"告警不存在或已处理");}
}
