package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SubmissionResubmitDTO(
    @Size(max=50000) String content,
    List<Long> fileIds,
    @Min(1) int expectedVersion
) {
    public List<Long> safeFileIds() { return fileIds == null ? List.of() : fileIds; }
}
