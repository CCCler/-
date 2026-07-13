package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Min;

public record ReviewStartDTO(@Min(1) int expectedSubmissionVersion) {
}
