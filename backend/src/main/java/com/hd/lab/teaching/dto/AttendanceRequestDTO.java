package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record AttendanceRequestDTO(
    @NotEmpty(message = "请选择需要发起签到的实验任务")
    List<Long> taskIds,
    @NotNull(message = "签到开始时间不能为空")
    LocalDateTime startTime,
    @NotNull(message = "签到结束时间不能为空")
    LocalDateTime endTime,
    String remark
) {
}
