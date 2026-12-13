package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CityGoodsPrice {
    private Integer id;
    private Integer cityId;
    private Integer goodsId;
    private BigDecimal buyPrice;
    private BigDecimal sellPrice;
    private Integer supply;
    /** 该城该商品的供给上限，用于稀缺度定价（数据库列 max_supply 真实存在） */
    private Integer maxSupply;
    private LocalDateTime lastUpdated;
}
