package com.hd.lab.monitor.service;

import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class MonitorAlertEvaluationService {
    private final JdbcTemplate jdbc; private final TransactionTemplate transactions; private final MonitorAlertPersistenceService alerts;
    public MonitorAlertEvaluationService(JdbcTemplate jdbc, TransactionTemplate transactions, MonitorAlertPersistenceService alerts){this.jdbc=jdbc;this.transactions=transactions;this.alerts=alerts;}

    public void evaluate(MonitorCollectionResult result){
        List<Long> ids=jdbc.queryForList("SELECT id FROM system_monitor_rule WHERE enabled=1 AND deleted=0",Long.class);
        for(Long id:ids) try{transactions.executeWithoutResult(status->evaluateLocked(id,result));}catch(RuntimeException ignored){/* isolate rules */}
    }

    private void evaluateLocked(Long id,MonitorCollectionResult result){
        List<Map<String,Object>> rows=jdbc.queryForList("SELECT * FROM system_monitor_rule WHERE id=? AND enabled=1 AND deleted=0 FOR UPDATE",id);
        if(rows.isEmpty())return; Map<String,Object> rule=rows.get(0);
        LocalDateTime last=localDateTime(rule.get("last_evaluated_at"));
        int interval=((Number)rule.get("evaluation_interval_seconds")).intValue();
        if(last!=null&&result.collectedAt().isBefore(last.plusSeconds(interval)))return;
        String code=String.valueOf(rule.get("metric_code")),type=String.valueOf(rule.get("dimension_type")),key=String.valueOf(rule.get("dimension_key"));
        CollectedMetric metric=result.metrics().stream().filter(m->code.equals(m.metricCode())&&type.equals(m.dimensionType())&&(key.equals(m.dimensionKey())||("*".equals(key)&&"current".equals(m.dimensionKey())))).findFirst().orElse(null);
        if(metric==null||metric.metricValue()==null)return;
        double value=metric.metricValue(),threshold=((Number)rule.get("threshold_value")).doubleValue();
        boolean breached=compare(value,threshold,String.valueOf(rule.get("rule_operator")));
        int triggers=((Number)rule.get("current_trigger_count")).intValue(),recovers=((Number)rule.get("current_recover_count")).intValue();
        if(breached){triggers++;recovers=0;}else{recovers++;triggers=0;}
        jdbc.update("UPDATE system_monitor_rule SET current_trigger_count=?,current_recover_count=?,last_metric_value=?,last_evaluated_at=?,version=version+1 WHERE id=?",
            triggers,recovers,value,Timestamp.valueOf(result.collectedAt()),id);
        int requiredTriggers=((Number)rule.get("consecutive_trigger_count")).intValue();
        int requiredRecovers=((Number)rule.get("consecutive_recover_count")).intValue();
        if(breached&&triggers>=requiredTriggers)alerts.openOrUpdate(rule,result.nodeKey(),code,type,"*".equals(key)?"current":key,value,result.collectedAt(),triggers);
        if(!breached&&recovers>=requiredRecovers)recover(id,value,result.collectedAt(),"METRIC_RECOVERED","指标连续恢复正常");
    }

    private boolean compare(double v,double t,String op){return switch(op){case"GT"->v>t;case"GTE"->v>=t;case"LT"->v<t;case"LTE"->v<=t;case"EQ"->Double.compare(v,t)==0;case"NE"->Double.compare(v,t)!=0;default->throw new IllegalArgumentException("unsupported rule operator");};}
    private void recover(Long ruleId,double value,LocalDateTime at,String reason,String remark){jdbc.update("""
        UPDATE system_alert_event SET status='RECOVERED',recovered_at=?,recovery_value=?,recovery_reason=?,recovery_remark=?,open_fingerprint=NULL,updated_at=NOW()
        WHERE rule_id=? AND status IN ('ACTIVE','ACKNOWLEDGED')
        """,Timestamp.valueOf(at),value,reason,remark,ruleId);}
    private LocalDateTime localDateTime(Object value){if(value instanceof Timestamp t)return t.toLocalDateTime();if(value instanceof LocalDateTime t)return t;return null;}
}
