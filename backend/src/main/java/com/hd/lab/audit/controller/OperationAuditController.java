package com.hd.lab.audit.controller;

import com.hd.lab.audit.dto.OperationAuditQuery;
import com.hd.lab.audit.service.OperationAuditQueryService;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class OperationAuditController {
    private final OperationAuditQueryService service;
    public OperationAuditController(OperationAuditQueryService service) { this.service = service; }

    @GetMapping("/operations") @PreAuthorize("hasAuthority('system:audit:view')")
    public ApiResponse<PageResult<Map<String,Object>>> page(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int size,
      @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
      @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
      @RequestParam(required=false) Long operatorId,@RequestParam(required=false) String username,@RequestParam(required=false) String module,
      @RequestParam(required=false) String operationType,@RequestParam(required=false) String action,@RequestParam(required=false) Boolean success,
      @RequestParam(required=false) String method,@RequestParam(required=false) String uri,@RequestParam(required=false) String traceId,@RequestParam(required=false) String keyword) {
        return ApiResponse.success(service.page(query(page,size,startTime,endTime,operatorId,username,module,operationType,action,success,method,uri,traceId,keyword)));
    }
    @GetMapping("/operations/{id}") @PreAuthorize("hasAuthority('system:audit:view')") public ApiResponse<Map<String,Object>> detail(@PathVariable long id){return ApiResponse.success(service.detail(id));}
    @GetMapping("/modules") @PreAuthorize("hasAuthority('system:audit:view')") public ApiResponse<List<Map<String,Object>>> modules(){return ApiResponse.success(service.modules());}
    @GetMapping("/statistics") @PreAuthorize("hasAuthority('system:audit:statistics')") public ApiResponse<Map<String,Object>> statistics(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,@RequestParam(required=false) String module){return ApiResponse.success(service.statistics(query(1,100,startTime,endTime,null,null,module,null,null,null,null,null,null,null)));}
    @GetMapping("/operations/export") @PreAuthorize("hasAuthority('system:audit:export')") public ApiResponse<List<Map<String,Object>>> export(@RequestParam(required=false) String module){return ApiResponse.success(service.export(query(1,100,null,null,null,null,module,null,null,null,null,null,null,null)));}
    private OperationAuditQuery query(int p,int s,LocalDateTime from,LocalDateTime to,Long uid,String user,String module,String type,String action,Boolean success,String method,String uri,String trace,String keyword){return new OperationAuditQuery(p,s,from,to,uid,user,module,type,action,success,method,uri,trace,keyword);}
}
