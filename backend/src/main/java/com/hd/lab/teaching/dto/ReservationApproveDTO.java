package com.hd.lab.teaching.dto;

import jakarta.validation.constraints.Size;

public record ReservationApproveDTO(@Size(max=500) String comment) {
}
