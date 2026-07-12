package com.hd.lab.monitor.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.monitor.dto.AlertAcknowledgeRequest;
import com.hd.lab.monitor.service.MonitorAlertService;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;import java.util.Map;

@RestController @RequestMapping("/api/system/monitor/alerts")
public class MonitorAlertController {
    private final MonitorAlertService service; public MonitorAlertController(MonitorAlertService service){this.service=service;}
    @GetMapping @PreAuthorize("hasAuthority('system:monitor:alert:view')") public ApiResponse<List<Map<String,Object>>> list(@RequestParam(name="status",required=false)String status){return ApiResponse.success(service.list(status));}
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('system:monitor:alert:view')") public ApiResponse<Map<String,Object>> detail(@PathVariable(name="id")Long id){return ApiResponse.success(service.detail(id));}
    @PutMapping("/{id}/acknowledge") @PreAuthorize("hasAuthority('system:monitor:alert:handle')")
    @OperationAudit(module="monitor",action="acknowledge_alert",operationName="确认监控告警",type=AuditOperationType.UPDATE,bizType="system_alert_event",bizIdExpression="#id")
    public ApiResponse<Void> acknowledge(@PathVariable(name="id")Long id,@Valid @RequestBody AlertAcknowledgeRequest request,@AuthenticationPrincipal LoginUser user){service.acknowledge(id,request.remark(),user.getUserId());return ApiResponse.success();}
}
