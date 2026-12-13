package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TavernIntel {
    private Integer id;
    private Integer userId;
    private String batchId;
    private String sourceType;
    private Integer cityId;
    private Integer goodsId;
    private BigDecimal buyPrice;
    private BigDecimal sellPrice;
    private String reliability;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}
