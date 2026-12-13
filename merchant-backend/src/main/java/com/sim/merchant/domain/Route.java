package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class Route {
    private Integer id;
    private Integer fromCityId;
    private Integer toCityId;
    private Integer distance;
    private Integer dangerLevel;
    private BigDecimal tollFee;
}
