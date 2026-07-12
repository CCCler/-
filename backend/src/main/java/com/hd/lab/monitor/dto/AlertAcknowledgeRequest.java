package com.hd.lab.monitor.dto;
import jakarta.validation.constraints.NotBlank;
public record AlertAcknowledgeRequest(@NotBlank String remark) {}
