package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record SubmissionCreateDTO(
    @Size(max=50000) String content,
    List<Long> fileIds
) {
    public List<Long> safeFileIds() { return fileIds == null ? List.of() : fileIds; }
}
