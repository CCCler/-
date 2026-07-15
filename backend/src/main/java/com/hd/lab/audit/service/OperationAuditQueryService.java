package com.hd.lab.audit.service;

import com.hd.lab.audit.dto.OperationAuditQuery;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OperationAuditQueryService {
    private final JdbcTemplate jdbc;
    public OperationAuditQueryService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public PageResult<Map<String,Object>> page(OperationAuditQuery q) {
        QueryParts parts = where(q);
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM operation_log" + parts.sql, Long.class, parts.args.toArray());
        List<Object> args = new ArrayList<>(parts.args);
        args.add(q.safeSize()); args.add((q.safePage() - 1) * q.safeSize());
        List<Map<String,Object>> rows = jdbc.queryForList("""
            SELECT id,audit_no AS auditNo,operation_name AS operationName,module,operation_type AS operationType,
              action,biz_type AS bizType,biz_id AS bizId,operator_id AS operatorId,
              operator_username AS operatorUsername,operator_real_name AS operatorRealName,
              operator_roles AS operatorRoles,request_method AS requestMethod,request_uri AS requestUri,
              client_ip AS clientIp,success,http_status AS httpStatus,business_code AS businessCode,
              cost_ms AS costMs,created_at AS createdAt
            FROM operation_log
            """ + parts.sql + " ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?", args.toArray());
        return new PageResult<>(rows, total, q.safePage(), q.safeSize());
    }

    public Map<String,Object> detail(long id) {
        List<Map<String,Object>> rows = jdbc.queryForList("""
            SELECT id,audit_no AS auditNo,operation_name AS operationName,module,operation_type AS operationType,
              action,biz_type AS bizType,biz_id AS bizId,operator_id AS operatorId,
              operator_username AS operatorUsername,operator_real_name AS operatorRealName,operator_roles AS operatorRoles,
              detail,request_method AS requestMethod,request_uri AS requestUri,controller_method AS controllerMethod,
              request_params AS requestParams,response_summary AS responseSummary,change_summary AS changeSummary,
              client_ip AS clientIp,user_agent AS userAgent,trace_id AS traceId,success,http_status AS httpStatus,
              business_code AS businessCode,error_type AS errorType,error_message AS errorMessage,cost_ms AS costMs,
              source,service_name AS serviceName,created_at AS createdAt FROM operation_log WHERE id=?
            """, id);
        if (rows.isEmpty()) throw new BusinessException(ErrorCode.BAD_REQUEST, "审计记录不存在");
        return rows.get(0);
    }

    public Map<String,Object> statistics(OperationAuditQuery q) {
        QueryParts parts = where(q);
        Map<String,Object> row = jdbc.queryForMap("""
            SELECT COUNT(*) AS totalCount,COALESCE(SUM(success=1),0) AS successCount,
              COALESCE(SUM(success=0),0) AS failureCount,COALESCE(AVG(cost_ms),0) AS averageCostMs
            FROM operation_log
            """ + parts.sql, parts.args.toArray());
        Map<String,Object> result = new LinkedHashMap<>(row);
        result.put("todayCount", jdbc.queryForObject(
                "SELECT COUNT(*) FROM operation_log" + parts.sql + " AND created_at>=CURRENT_DATE",
                Long.class,
                parts.args.toArray()));
        return result;
    }

    public List<Map<String,Object>> modules() {
        return jdbc.queryForList("""
            SELECT module,COUNT(*) AS count
            FROM operation_log
            WHERE module IS NOT NULL AND module<>''
            GROUP BY module
            ORDER BY COUNT(*) DESC,module
            """);
    }

    public List<Map<String,Object>> export(OperationAuditQuery q) { return page(new OperationAuditQuery(1,100,q.startTime(),q.endTime(),q.operatorId(),q.username(),q.module(),q.operationType(),q.action(),q.success(),q.method(),q.uri(),q.traceId(),q.keyword())).getRecords(); }

    private QueryParts where(OperationAuditQuery q) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1"); List<Object> args = new ArrayList<>();
        add(sql,args," AND created_at>=?",q.startTime()==null?null:Timestamp.valueOf(q.startTime()));
        add(sql,args," AND created_at<=?",q.endTime()==null?null:Timestamp.valueOf(q.endTime()));
        add(sql,args," AND operator_id=?",q.operatorId()); addLike(sql,args,"operator_username",q.username());
        add(sql,args," AND module=?",q.module()); add(sql,args," AND operation_type=?",q.operationType());
        add(sql,args," AND action=?",q.action()); add(sql,args," AND success=?",q.success());
        add(sql,args," AND request_method=?",q.method()); addLike(sql,args,"request_uri",q.uri());
        add(sql,args," AND trace_id=?",q.traceId());
        if(q.keyword()!=null&&!q.keyword().isBlank()){sql.append(" AND (operation_name LIKE ? OR detail LIKE ? OR operator_username LIKE ?)"); String v="%"+q.keyword()+"%";args.add(v);args.add(v);args.add(v);}
        return new QueryParts(sql.toString(),args);
    }
    private void add(StringBuilder sql,List<Object> args,String clause,Object value){if(value!=null&&(!(value instanceof String s)||!s.isBlank())){sql.append(clause);args.add(value);}}
    private void addLike(StringBuilder sql,List<Object> args,String column,String value){if(value!=null&&!value.isBlank()){sql.append(" AND ").append(column).append(" LIKE ?");args.add("%"+value+"%");}}
    private record QueryParts(String sql,List<Object> args){}
}
