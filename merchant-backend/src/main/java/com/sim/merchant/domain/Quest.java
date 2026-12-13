package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Quest {
    private Integer id;
    private Integer userId;
    private String questType;      // deliver/buy/search
    private Integer goodsId;
    private String goodsName;
    private Integer fromCityId;
    private Integer toCityId;
    private Integer requiredQty;
    private BigDecimal rewardPerUnit;
    private BigDecimal bonusReward;
    private String status;          // active/completed/expired
    private LocalDateTime acceptedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
}
