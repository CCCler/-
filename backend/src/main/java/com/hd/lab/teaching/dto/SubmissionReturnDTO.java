package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmissionReturnDTO(@NotBlank @Size(max=1000) String comment) {
}
