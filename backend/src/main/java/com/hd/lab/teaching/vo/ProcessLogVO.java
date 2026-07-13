package com.hd.lab.teaching.vo;

import java.time.LocalDateTime;

public record ProcessLogVO(Long id,Long processId,Long operatorId,String operatorName,String actionType,String content,LocalDateTime createdAt) {
}
