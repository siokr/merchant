package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PlayerItem {
    private Integer id;
    private Integer userId;
    private Integer slotIndex;
    private String itemType;
    private String itemName;
    private String effectType;
    private BigDecimal effectValue;
    private Integer quantity;
    private Integer isConsumable;
}
