package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record ProcessAttendanceVO(Long id,Long studentId,String studentName,String status,LocalDateTime checkInAt,LocalDateTime checkOutAt,String source) {
}
