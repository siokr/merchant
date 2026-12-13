package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class Goods {
    private Integer id;
    private String name;
    private String category;
    private BigDecimal basePrice;
    private BigDecimal weight;
    private Integer fragility;
    private Integer legality;
}
