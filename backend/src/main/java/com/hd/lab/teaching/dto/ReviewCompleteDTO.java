package com.hd.lab.teaching.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ReviewCompleteDTO(
    @NotNull @DecimalMin(value="0.00") BigDecimal score,
    @Size(max=1000) String comment,
    @Size(max=500) String reason,
    List<@Valid ReviewItemDTO> items
) {
    public List<ReviewItemDTO> safeItems(){return items==null?List.of():items;}
}
