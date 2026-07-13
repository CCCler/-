package com.hd.lab.monitor;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;

@RestController @RequestMapping("/api/monitor")
public class MonitorController {
 private final MonitorService service; private final MonitorP1Service p1;private final MonitorP15Service p15;private final MonitorP21Service p21;private final MonitorRealtimeService realtimeService;
 public MonitorController(MonitorService service,MonitorP1Service p1,MonitorP15Service p15,MonitorP21Service p21,MonitorRealtimeService realtimeService){this.service=service;this.p1=p1;this.p15=p15;this.p21=p21;this.realtimeService=realtimeService;}
 @PostMapping("/data/report") @PreAuthorize("hasAuthority('monitor:data:report')")
 public ApiResponse<Map<String,Object>> report(@Valid @RequestBody MonitorRequests.DataReport r){return ApiResponse.success(service.report(r));}
 @GetMapping("/overview") @PreAuthorize("isAuthenticated()")
 public ApiResponse<Map<String,Object>> overview(){return ApiResponse.success(service.overview());}
 @GetMapping("/realtime/overview") @PreAuthorize("isAuthenticated()")
 public ApiResponse<Map<String,Object>> realtimeOverview(@RequestParam(required=false)Long laboratoryId,@RequestParam(required=false)String metricCode,@RequestParam(required=false)String deviceStatus,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime startTime,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime endTime){return ApiResponse.success(realtimeService.overview(laboratoryId,metricCode,deviceStatus,startTime,endTime));}
 @GetMapping("/environment/realtime") @PreAuthorize("isAuthenticated()")
 public ApiResponse<List<Map<String,Object>>> realtime(@RequestParam(required=false)Long laboratoryId,@RequestParam(required=false)String metricCode){return ApiResponse.success(service.realtime(laboratoryId,metricCode));}
 @GetMapping("/environment/history") @PreAuthorize("isAuthenticated()")
 public ApiResponse<Map<String,Object>> history(@RequestParam(required=false)Long laboratoryId,@RequestParam(required=false)String metricCode,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime startTime,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime endTime,@RequestParam(defaultValue="1")int pageNum,@RequestParam(defaultValue="20")int pageSize){return ApiResponse.success(service.history(laboratoryId,metricCode,startTime,endTime,pageNum,pageSize));}
 @GetMapping("/alarms") @PreAuthorize("isAuthenticated()") public ApiResponse<Map<String,Object>> alarms(@RequestParam(defaultValue="1")int pageNum,@RequestParam(defaultValue="20")int pageSize){return ApiResponse.success(service.alarms(pageNum,pageSize));}
 @PostMapping("/alarms/{id}/{operation}") @PreAuthorize("(#operation.equalsIgnoreCase('close') and hasAuthority('monitor:alarm:close')) or (!#operation.equalsIgnoreCase('close') and hasAuthority('monitor:alarm:handle'))") public ApiResponse<Void> operate(@PathVariable long id,@PathVariable String operation,@RequestBody(required=false)MonitorRequests.AlarmOperation body,@AuthenticationPrincipal LoginUser user){service.operate(id,operation.replace('-','_').toUpperCase(Locale.ROOT),body==null?null:body.content(),user);return ApiResponse.success();}
 @GetMapping("/alarm-rules") @PreAuthorize("isAuthenticated()") public ApiResponse<Map<String,Object>> rules(@RequestParam(defaultValue="1")int pageNum,@RequestParam(defaultValue="20")int pageSize){return ApiResponse.success(service.rules(pageNum,pageSize));}
 @PostMapping("/alarm-rules") @PreAuthorize("hasAuthority('monitor:rule:create')") public ApiResponse<Long> create(@Valid@RequestBody MonitorRequests.RuleRequest r,@AuthenticationPrincipal LoginUser u){return ApiResponse.success(service.saveRule(null,r,u));}
 @PutMapping("/alarm-rules/{id}") @PreAuthorize("hasAuthority('monitor:rule:update')") public ApiResponse<Long> update(@PathVariable long id,@Valid@RequestBody MonitorRequests.RuleRequest r,@AuthenticationPrincipal LoginUser u){return ApiResponse.success(service.saveRule(id,r,u));}
 @DeleteMapping("/alarm-rules/{id}") @PreAuthorize("hasAuthority('monitor:rule:delete')") public ApiResponse<Void> delete(@PathVariable long id){service.deleteRule(id);return ApiResponse.success();}
 @PostMapping("/energy/report") @PreAuthorize("isAuthenticated()") public ApiResponse<Map<String,Object>> energyReport(@Valid@RequestBody MonitorRequests.EnergyReport r){return ApiResponse.success(p1.report(r));}
 @GetMapping("/energy/realtime") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> energyRealtime(@RequestParam(required=false)Long laboratoryId,@RequestParam(required=false)Long deviceId,@RequestParam(required=false)String energyType){return ApiResponse.success(p1.realtime(laboratoryId,deviceId,energyType));}
 @GetMapping("/energy/history") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> energyHistory(@RequestParam(required=false)Long laboratoryId,@RequestParam(required=false)Long deviceId,@RequestParam(required=false)String energyType,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime startTime,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)LocalDateTime endTime){return ApiResponse.success(p1.history(laboratoryId,deviceId,energyType,startTime,endTime));}
 @GetMapping("/energy/ranking") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> energyRanking(@RequestParam(defaultValue="LABORATORY")String targetType,@RequestParam(defaultValue="ELECTRICITY")String energyType,@RequestParam(required=false)LocalDate startDate,@RequestParam(required=false)LocalDate endDate){return ApiResponse.success(p1.ranking(targetType,energyType,startDate,endDate));}
 @GetMapping("/energy/abnormal") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> energyAbnormal(){return ApiResponse.success(p1.abnormal());}
 @GetMapping("/device-health/trend") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> healthTrend(@RequestParam(required=false)Long deviceId){return ApiResponse.success(p1.healthTrend(deviceId));}
 @GetMapping("/device-health/analysis") @PreAuthorize("isAuthenticated()") public ApiResponse<Map<String,Object>> healthAnalysis(){return ApiResponse.success(p1.healthAnalysis());}
 @PostMapping("/device-health/snapshot") @PreAuthorize("hasAuthority('monitor:maintenance:view')") public ApiResponse<Integer> healthSnapshot(){return ApiResponse.success(p1.snapshotHealth());}
 @GetMapping("/maintenance/reminders") @PreAuthorize("isAuthenticated()") public ApiResponse<List<Map<String,Object>>> reminders(){return ApiResponse.success(p15.maintenanceReminders());}
 @GetMapping("/reports/analysis") @PreAuthorize("isAuthenticated()") public ApiResponse<Map<String,Object>> reports(@RequestParam LocalDate startDate,@RequestParam LocalDate endDate){return ApiResponse.success(p1.reportSummary(startDate,endDate));}
 @GetMapping("/export/{type}") @PreAuthorize("hasAuthority('monitor:report:export')") public void export(@PathVariable String type,@RequestParam LocalDate startDate,@RequestParam LocalDate endDate,HttpServletResponse response)throws IOException{byte[] body=p1.export(type,startDate,endDate);response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");response.setHeader("Content-Disposition","attachment; filename=monitor-"+type+".xlsx");response.getOutputStream().write(body);}
 @GetMapping("/dashboard") @PreAuthorize("isAuthenticated()")public ApiResponse<Map<String,Object>> dashboard(){return ApiResponse.success(p15.dashboard());}
 @GetMapping("/map") @PreAuthorize("isAuthenticated()")public ApiResponse<Map<String,Object>> map(@RequestParam(required=false)String buildingId,@RequestParam(required=false)String floor,@RequestParam(required=false)String status,@RequestParam(required=false)String keyword){return ApiResponse.success(p15.mapOverview(buildingId,floor,status,keyword));}
 @GetMapping("/map/{laboratoryId}") @PreAuthorize("isAuthenticated()")public ApiResponse<Map<String,Object>> mapDetail(@PathVariable long laboratoryId){return ApiResponse.success(p15.mapDetail(laboratoryId));}
 @GetMapping("/energy/empty-abnormal") @PreAuthorize("hasAuthority('monitor:energy:analysis')")public ApiResponse<List<Map<String,Object>>> emptyAbnormal(){return ApiResponse.success(p15.emptyAbnormal());}
 @GetMapping("/laboratory/compare") @PreAuthorize("hasAuthority('monitor:energy:analysis')")public ApiResponse<List<Map<String,Object>>> compare(){return ApiResponse.success(p15.compareLabs());}
 @GetMapping("/device-health/decline-ranking") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> decline(){return ApiResponse.success(p15.declineRanking());}
 @GetMapping("/occupancy/{laboratoryId}") @PreAuthorize("isAuthenticated()")public ApiResponse<Map<String,Object>> occupancy(@PathVariable long laboratoryId){return ApiResponse.success(p15.occupancy(laboratoryId));}
 @PostMapping("/devices/runtime") @PreAuthorize("hasAuthority('monitor:device:runtime:report')")public ApiResponse<Void> runtime(@Valid@RequestBody MonitorRequests.RuntimeStatus r){p15.runtime(r);return ApiResponse.success();}
 @GetMapping("/laboratory/types") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> labTypes(){return ApiResponse.success(p15.labTypes());}
 @GetMapping("/risk/device") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> deviceRisks(){return ApiResponse.success(p21.deviceRisks());}
 @GetMapping("/environment/prediction") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> environmentPrediction(@RequestParam(required=false)String metricCode,@RequestParam(required=false)Integer horizonHours){return ApiResponse.success(p21.environmentPrediction(metricCode,horizonHours));}
 @GetMapping("/energy/prediction") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> energyPrediction(@RequestParam(required=false)String energyType,@RequestParam(required=false)Integer horizonDays){return ApiResponse.success(p21.energyPrediction(energyType,horizonDays));}
 @GetMapping("/recommendations") @PreAuthorize("isAuthenticated()")public ApiResponse<List<Map<String,Object>>> recommendations(){return ApiResponse.success(p21.recommendations());}
}
