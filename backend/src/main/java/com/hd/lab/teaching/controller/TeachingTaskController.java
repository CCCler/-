package com.hd.lab.teaching.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.enums.AuditOperationType;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.CreateTaskDTO;
import com.hd.lab.teaching.dto.TaskQueryDTO;
import com.hd.lab.teaching.dto.UpdateTaskDTO;
import com.hd.lab.teaching.service.TeachingTaskService;
import com.hd.lab.teaching.vo.TaskDetailVO;
import com.hd.lab.teaching.vo.TaskListVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teaching/tasks")
public class TeachingTaskController {

    private final TeachingTaskService service;

    public TeachingTaskController(TeachingTaskService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('teaching:task:view','teaching:view','room:view')")
    public ApiResponse<PageResult<TaskListVO>> page(
        @RequestParam(name="page",defaultValue="1") int page,
        @RequestParam(name="size",defaultValue="20") int size,
        @RequestParam(name="keyword",required=false) String keyword,
        @RequestParam(name="courseId",required=false) Long courseId,
        @RequestParam(name="status",required=false) String status,
        @AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.page(new TaskQueryDTO(page,size,keyword,courseId,status),user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('teaching:task:view','teaching:view','room:view')")
    public ApiResponse<TaskDetailVO> detail(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.detail(id,user));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('teaching:task:manage')")
    @OperationAudit(module="teaching",action="create_task",operationName="创建实验任务",type=AuditOperationType.CREATE,bizType="experiment_task",recordResponse=true)
    public ApiResponse<TaskDetailVO> create(@Valid @RequestBody CreateTaskDTO dto,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.create(dto,user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('teaching:task:manage')")
    @OperationAudit(module="teaching",action="update_task",operationName="修改实验任务",type=AuditOperationType.UPDATE,bizType="experiment_task",bizIdExpression="#id")
    public ApiResponse<TaskDetailVO> update(@PathVariable(name="id") Long id,@Valid @RequestBody UpdateTaskDTO dto,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.update(id,dto,user));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('teaching:task:publish')")
    @OperationAudit(module="teaching",action="publish_task",operationName="发布实验任务",type=AuditOperationType.UPDATE,bizType="experiment_task",bizIdExpression="#id")
    public ApiResponse<TaskDetailVO> publish(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.publish(id,user));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAuthority('teaching:task:manage')")
    @OperationAudit(module="teaching",action="close_task",operationName="关闭实验任务",type=AuditOperationType.UPDATE,bizType="experiment_task",bizIdExpression="#id")
    public ApiResponse<TaskDetailVO> close(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.close(id,user));
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('teaching:task:manage')")
    @OperationAudit(module="teaching",action="archive_task",operationName="归档实验任务",type=AuditOperationType.UPDATE,bizType="experiment_task",bizIdExpression="#id")
    public ApiResponse<TaskDetailVO> archive(@PathVariable(name="id") Long id,@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(service.archive(id,user));
    }
}
