package com.hd.lab.teaching.vo;

import java.math.BigDecimal;

public record ReviewItemVO(Long id,String itemName,BigDecimal maxScore,BigDecimal score,String comment,Integer sortOrder) {
}
