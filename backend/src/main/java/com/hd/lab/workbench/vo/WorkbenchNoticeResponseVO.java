package com.hd.lab.workbench.vo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record WorkbenchNoticeResponseVO(
    LocalDateTime generatedAt,
    int total,
    Map<String, Long> summary,
    List<WorkbenchNoticeVO> items
) {}
