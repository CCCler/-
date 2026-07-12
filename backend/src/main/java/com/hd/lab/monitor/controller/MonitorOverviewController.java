package com.hd.lab.monitor.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.monitor.service.MonitorQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/monitor")
public class MonitorOverviewController {
    private final MonitorQueryService service;
    public MonitorOverviewController(MonitorQueryService service){this.service=service;}
    @GetMapping("/overview") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> overview(){return ApiResponse.success(service.realtime(null));}
    @GetMapping("/resources") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> resources(){return ApiResponse.success(service.realtime("system"));}
    @GetMapping("/jvm") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> jvm(){return ApiResponse.success(service.realtime("jvm"));}
    @GetMapping("/datasource") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> datasource(){return ApiResponse.success(service.realtime("datasource"));}
    @GetMapping("/business-health") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> business(){return ApiResponse.success(service.realtime("business"));}
    @GetMapping("/trends") @PreAuthorize("hasAuthority('system:monitor:trend')") public ApiResponse<List<Map<String,Object>>> trends(
      @RequestParam(name="metricCode")String metricCode,@RequestParam(name="dimensionKey",defaultValue="current")String dimensionKey,
      @RequestParam(name="startTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime start,
      @RequestParam(name="endTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime end){return ApiResponse.success(service.trend(metricCode,dimensionKey,start,end));}
    @GetMapping("/performance/operations") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> operations(
      @RequestParam(name="startTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime start,@RequestParam(name="endTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime end){return ApiResponse.success(service.operationPerformance(start,end));}
    @GetMapping("/performance/open-api") @PreAuthorize("hasAuthority('system:monitor:view')") public ApiResponse<Map<String,Object>> openApi(
      @RequestParam(name="startTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime start,@RequestParam(name="endTime")@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime end){return ApiResponse.success(service.openApiPerformance(start,end));}
}
