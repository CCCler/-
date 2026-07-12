package com.hd.lab.monitor.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.monitor.dto.MonitorRuleRequest;
import com.hd.lab.monitor.metric.MonitorMetricDefinition;
import com.hd.lab.monitor.metric.MonitorMetricCatalog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class MonitorRuleService {
    private final JdbcTemplate jdbc;
    public MonitorRuleService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public List<Map<String,Object>> list(){return jdbc.queryForList("SELECT * FROM system_monitor_rule WHERE deleted=0 ORDER BY id DESC").stream().map(this::toResponse).toList();}

    @Transactional public Map<String,Object> create(MonitorRuleRequest r,Long userId){validate(r);jdbc.update("""
        INSERT INTO system_monitor_rule(rule_code,rule_name,metric_code,node_key,dimension_type,dimension_key,rule_operator,threshold_value,severity,
          consecutive_trigger_count,consecutive_recover_count,evaluation_interval_seconds,enabled,created_by,updated_by)
        VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """,r.ruleCode(),r.ruleName(),r.metricCode(),r.nodeKey(),r.dimensionType(),r.dimensionKey(),r.operator(),r.thresholdValue(),r.severity(),r.consecutiveTriggerCount(),r.consecutiveRecoverCount(),r.evaluationIntervalSeconds(),r.enabled(),userId,userId);return Map.of("ruleCode",r.ruleCode());}

    @Transactional public void update(Long id,MonitorRuleRequest r,Long userId){validate(r);recover(id,"RULE_CHANGED","规则核心条件已修改");int rows=jdbc.update("""
        UPDATE system_monitor_rule SET rule_name=?,metric_code=?,node_key=?,dimension_type=?,dimension_key=?,rule_operator=?,threshold_value=?,severity=?,
          consecutive_trigger_count=?,consecutive_recover_count=?,evaluation_interval_seconds=?,enabled=?,current_trigger_count=0,current_recover_count=0,
          last_metric_value=NULL,last_evaluated_at=NULL,updated_by=?,version=version+1 WHERE id=? AND deleted=0 AND version=?
        """,r.ruleName(),r.metricCode(),r.nodeKey(),r.dimensionType(),r.dimensionKey(),r.operator(),r.thresholdValue(),r.severity(),r.consecutiveTriggerCount(),r.consecutiveRecoverCount(),r.evaluationIntervalSeconds(),r.enabled(),userId,id,r.version());if(rows==0)throw new BusinessException(ErrorCode.BAD_REQUEST,"规则已被其他操作更新");}

    @Transactional public void status(Long id,boolean enabled,int version,Long userId){if(!enabled)recover(id,"RULE_DISABLED","规则已禁用");int rows=jdbc.update("UPDATE system_monitor_rule SET enabled=?,current_trigger_count=0,current_recover_count=0,last_metric_value=NULL,last_evaluated_at=NULL,updated_by=?,version=version+1 WHERE id=? AND deleted=0 AND version=?",enabled,userId,id,version);if(rows==0)throw new BusinessException(ErrorCode.BAD_REQUEST,"规则已被其他操作更新");}
    @Transactional public void delete(Long id,int version,Long userId){recover(id,"RULE_DELETED","规则已删除");int rows=jdbc.update("UPDATE system_monitor_rule SET deleted=1,enabled=0,current_trigger_count=0,current_recover_count=0,last_metric_value=NULL,last_evaluated_at=NULL,updated_by=?,version=version+1 WHERE id=? AND deleted=0 AND version=?",userId,id,version);if(rows==0)throw new BusinessException(ErrorCode.BAD_REQUEST,"规则已被其他操作更新");}
    private void recover(Long id,String reason,String remark){jdbc.update("UPDATE system_alert_event SET status='RECOVERED',recovered_at=NOW(3),recovery_reason=?,recovery_remark=?,open_fingerprint=NULL,updated_at=NOW() WHERE rule_id=? AND status IN ('ACTIVE','ACKNOWLEDGED')",reason,remark,id);}
    private void validate(MonitorRuleRequest r){MonitorMetricDefinition d;try{d=MonitorMetricCatalog.require(r.metricCode());}catch(IllegalArgumentException ex){throw new BusinessException(ErrorCode.BAD_REQUEST,ex.getMessage());}if(!d.alertable())throw new BusinessException(ErrorCode.BAD_REQUEST,"指标不允许告警");if("*".equals(r.dimensionKey())&&!d.wildcardAlertAllowed())throw new BusinessException(ErrorCode.BAD_REQUEST,"该指标必须指定唯一维度");if(r.evaluationIntervalSeconds()<60)throw new BusinessException(ErrorCode.BAD_REQUEST,"评估周期不得少于60秒");}
    private Map<String,Object> toResponse(Map<String,Object> row){
        Map<String,Object> result=new java.util.LinkedHashMap<>();
        result.put("id",row.get("id"));result.put("ruleCode",value(row,"rule_code","ruleCode"));result.put("ruleName",value(row,"rule_name","ruleName"));
        result.put("metricCode",value(row,"metric_code","metricCode"));result.put("nodeKey",value(row,"node_key","nodeKey"));
        result.put("dimensionType",value(row,"dimension_type","dimensionType"));result.put("dimensionKey",value(row,"dimension_key","dimensionKey"));
        result.put("operator",value(row,"rule_operator","operator"));result.put("thresholdValue",value(row,"threshold_value","thresholdValue"));
        result.put("severity",row.get("severity"));result.put("consecutiveTriggerCount",value(row,"consecutive_trigger_count","consecutiveTriggerCount"));
        result.put("consecutiveRecoverCount",value(row,"consecutive_recover_count","consecutiveRecoverCount"));
        result.put("evaluationIntervalSeconds",value(row,"evaluation_interval_seconds","evaluationIntervalSeconds"));
        Object enabled=row.get("enabled");result.put("enabled",enabled instanceof Boolean b?b:enabled instanceof Number n&&n.intValue()==1);
        result.put("currentTriggerCount",value(row,"current_trigger_count","currentTriggerCount"));result.put("currentRecoverCount",value(row,"current_recover_count","currentRecoverCount"));
        result.put("lastValue",value(row,"last_metric_value","lastValue"));result.put("lastEvaluatedAt",value(row,"last_evaluated_at","lastEvaluatedAt"));
        result.put("version",row.get("version"));result.put("createdAt",value(row,"created_at","createdAt"));result.put("updatedAt",value(row,"updated_at","updatedAt"));return result;
    }
    private Object value(Map<String,Object> row,String snake,String camel){return row.containsKey(snake)?row.get(snake):row.get(camel);}
}
