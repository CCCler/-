package com.hd.lab.teaching.vo;

import java.util.List;
import java.util.Map;

public record TeachingStatisticsVO(
    String scope,
    Map<String, Object> metrics,
    List<StatisticsSeriesVO> series,
    Map<String, Object> appliedFilters
) {}
