package com.hd.lab.teaching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationCreateDTO(
    @NotNull Long taskId,Long classId,@NotNull Long roomId,@NotNull @Future LocalDateTime startTime,
    @NotNull @Future LocalDateTime endTime,@Min(1) int studentCount,
    @NotBlank @Size(max=500) String applyReason,List<@Valid ReservationEquipmentDTO> equipments
) {
    public List<ReservationEquipmentDTO> safeEquipments(){return equipments==null?List.of():equipments;}
}
