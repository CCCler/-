package com.hd.lab.monitor.controller;

import com.hd.lab.audit.annotation.OperationAudit;import com.hd.lab.audit.enums.AuditOperationType;import com.hd.lab.common.ApiResponse;
import com.hd.lab.monitor.dto.MonitorRuleRequest;import com.hd.lab.monitor.service.MonitorRuleService;import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.web.bind.annotation.*;
import java.util.List;import java.util.Map;

@RestController @RequestMapping("/api/system/monitor/rules") @PreAuthorize("hasAuthority('system:monitor:rule:manage')")
public class MonitorRuleController {
    private final MonitorRuleService service;public MonitorRuleController(MonitorRuleService service){this.service=service;}
    @GetMapping public ApiResponse<List<Map<String,Object>>> list(){return ApiResponse.success(service.list());}
    @PostMapping @OperationAudit(module="monitor",action="create_monitor_rule",operationName="新增监控规则",type=AuditOperationType.CREATE,bizType="system_monitor_rule",recordResponse=true)
    public ApiResponse<Map<String,Object>> create(@Valid @RequestBody MonitorRuleRequest request,@AuthenticationPrincipal LoginUser user){return ApiResponse.success(service.create(request,user.getUserId()));}
    @PutMapping("/{id}") @OperationAudit(module="monitor",action="update_monitor_rule",operationName="修改监控规则",type=AuditOperationType.UPDATE,bizType="system_monitor_rule",bizIdExpression="#id")
    public ApiResponse<Void> update(@PathVariable(name="id")Long id,@Valid @RequestBody MonitorRuleRequest request,@AuthenticationPrincipal LoginUser user){service.update(id,request,user.getUserId());return ApiResponse.success();}
    public record StatusBody(boolean enabled,int version){}
    @PutMapping("/{id}/status") @OperationAudit(module="monitor",action="change_monitor_rule_status",operationName="启停监控规则",type=AuditOperationType.UPDATE,bizType="system_monitor_rule",bizIdExpression="#id")
    public ApiResponse<Void> status(@PathVariable(name="id")Long id,@RequestBody StatusBody body,@AuthenticationPrincipal LoginUser user){service.status(id,body.enabled(),body.version(),user.getUserId());return ApiResponse.success();}
    @DeleteMapping("/{id}") @OperationAudit(module="monitor",action="delete_monitor_rule",operationName="删除监控规则",type=AuditOperationType.DELETE,bizType="system_monitor_rule",bizIdExpression="#id")
    public ApiResponse<Void> delete(@PathVariable(name="id")Long id,@RequestParam(name="version")int version,@AuthenticationPrincipal LoginUser user){service.delete(id,version,user.getUserId());return ApiResponse.success();}
}
