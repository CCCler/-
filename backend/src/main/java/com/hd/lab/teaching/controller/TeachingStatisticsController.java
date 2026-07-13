package com.hd.lab.teaching.controller;

import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.TeachingStatisticsQueryDTO;
import com.hd.lab.teaching.service.TeachingStatisticsService;
import com.hd.lab.teaching.vo.TeachingStatisticsVO;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.function.BiFunction;

@RestController
@RequestMapping("/api/teaching/statistics")
@PreAuthorize("hasAuthority('teaching:statistics:view')")
public class TeachingStatisticsController {
    private final TeachingStatisticsService service;
    public TeachingStatisticsController(TeachingStatisticsService service){this.service=service;}

    @GetMapping("/overview") public ApiResponse<TeachingStatisticsVO> overview(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::overview);}
    @GetMapping("/tasks") public ApiResponse<TeachingStatisticsVO> tasks(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::tasks);}
    @GetMapping("/submissions") public ApiResponse<TeachingStatisticsVO> submissions(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::submissions);}
    @GetMapping("/scores") public ApiResponse<TeachingStatisticsVO> scores(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::scores);}
    @GetMapping("/processes") public ApiResponse<TeachingStatisticsVO> processes(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::processes);}
    @GetMapping("/resources") public ApiResponse<TeachingStatisticsVO> resources(Params p,@AuthenticationPrincipal LoginUser u){return ok(p,u,service::resources);}
    private ApiResponse<TeachingStatisticsVO> ok(Params p,LoginUser u,BiFunction<TeachingStatisticsQueryDTO,LoginUser,TeachingStatisticsVO> fn){return ApiResponse.success(fn.apply(p.dto(),u));}

    public record Params(
        @RequestParam(name="courseId",required=false) Long courseId,@RequestParam(name="classId",required=false) Long classId,
        @RequestParam(name="taskId",required=false) Long taskId,@RequestParam(name="teacherId",required=false) Long teacherId,
        @RequestParam(name="roomId",required=false) Long roomId,@RequestParam(name="equipmentId",required=false) Long equipmentId,
        @RequestParam(name="startTime",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
        @RequestParam(name="endTime",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ){TeachingStatisticsQueryDTO dto(){return new TeachingStatisticsQueryDTO(courseId,classId,taskId,teacherId,roomId,equipmentId,startTime,endTime);}}
}
