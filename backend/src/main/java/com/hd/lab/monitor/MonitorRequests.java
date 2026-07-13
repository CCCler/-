package com.hd.lab.monitor;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class MonitorRequests {
    private MonitorRequests() {}
    public record DataReport(@NotBlank String pointCode, @NotBlank String metricCode,
        @NotNull BigDecimal value, LocalDateTime collectTime) {}
    public record AlarmOperation(String content) {}
    public record EnergyReport(@NotNull Long laboratoryId, Long deviceId,
        @Pattern(regexp="ELECTRICITY|WATER|GAS|OTHER") String energyType,
        BigDecimal currentValue, @NotNull @DecimalMin("0") BigDecimal consumeValue,
        @NotBlank String unit, LocalDateTime collectTime) {}
    public record RuntimeStatus(@NotNull Long deviceId,@NotNull Long laboratoryId,
        @Pattern(regexp="ONLINE|OFFLINE|RUNNING|IDLE|FAULT|MAINTENANCE|DISABLED") String status,
        String source,String remark,LocalDateTime recordTime) {}
    public record RuleRequest(@NotBlank String ruleName, @NotBlank String alarmType,
        @NotBlank String targetType, Long targetId, @NotBlank String metricCode,
        @Pattern(regexp="GT|GE|LT|LE|EQ|NE") String operator, @NotNull BigDecimal thresholdValue,
        @NotNull @Min(0) Integer durationSeconds, @NotNull @Min(1) @Max(4) Integer alarmLevel,
        @NotNull Boolean enabled, String description) {}
}
