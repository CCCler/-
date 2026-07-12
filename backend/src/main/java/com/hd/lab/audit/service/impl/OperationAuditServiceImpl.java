package com.hd.lab.audit.service.impl;

import com.hd.lab.audit.context.AuditEvent;
import com.hd.lab.audit.service.OperationAuditService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationAuditServiceImpl implements OperationAuditService {
    private final JdbcTemplate jdbc;
    public OperationAuditServiceImpl(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(AuditEvent e) {
        jdbc.update("""
            INSERT INTO operation_log
            (audit_no,module,biz_id,biz_type,action,operation_name,operation_type,operator_id,
             operator_username,operator_real_name,operator_roles,detail,request_method,request_uri,
             controller_method,request_params,response_summary,change_summary,client_ip,user_agent,trace_id,
             success,http_status,business_code,error_type,error_message,cost_ms,source,service_name,created_at)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """, e.auditNo(), e.module(), e.bizId(), e.bizType(), e.action(), e.operationName(), e.operationType(),
            e.operatorId(), e.operatorUsername(), e.operatorRealName(), e.operatorRoles(), e.detail(),
            e.requestMethod(), e.requestUri(), e.controllerMethod(), e.requestParams(), e.responseSummary(),
            e.changeSummary(), e.clientIp(), e.userAgent(), e.traceId(), e.success(), e.httpStatus(),
            e.businessCode(), e.errorType(), e.errorMessage(), e.costMs(), e.source(), e.serviceName(), e.createdAt());
    }
}
