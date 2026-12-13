package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PlayerGoods {
    private Integer id;
    private Integer userId;
    private Integer goodsId;
    private Integer quantity;
    private Integer boughtAtCityId;
    private BigDecimal boughtPrice;
}
