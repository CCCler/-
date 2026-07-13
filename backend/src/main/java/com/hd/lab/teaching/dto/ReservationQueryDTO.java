package com.hd.lab.teaching.dto;

import java.time.LocalDateTime;

public record ReservationQueryDTO(int page,int size,String status,LocalDateTime startFrom,LocalDateTime startTo) {
}
