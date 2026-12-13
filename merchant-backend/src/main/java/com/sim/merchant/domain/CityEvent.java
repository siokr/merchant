package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CityEvent {
    private Integer id;
    private Integer cityId;
    private String cityName;
    private String eventType;     // 丰收/灾害/节日/战乱
    private Integer goodsId;       // 可选，影响特定商品
    private String goodsName;
    private Boolean cityWideImpact;
    private String effectDesc;
    private BigDecimal priceMultiplier;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
