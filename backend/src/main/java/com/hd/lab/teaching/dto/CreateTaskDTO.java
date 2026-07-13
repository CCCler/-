package com.hd.lab.teaching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record CreateTaskDTO(
    @NotNull Long courseId,
    @NotBlank @Size(max = 128) String title,
    @Size(max = 20000) String content,
    @NotNull @Future LocalDateTime deadline,
    Long roomId,
    List<Long> attachmentIds,
    List<@Valid TaskEquipmentDTO> equipmentRequirements
) {
    public List<Long> safeAttachmentIds() {
        return attachmentIds == null ? List.of() : attachmentIds;
    }

    public List<TaskEquipmentDTO> safeEquipmentRequirements() {
        return equipmentRequirements == null ? List.of() : equipmentRequirements;
    }
}
