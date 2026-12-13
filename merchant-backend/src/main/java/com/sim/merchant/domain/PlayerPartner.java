package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PlayerPartner {
    private Integer id;
    private Integer userId;
    private Integer slotIndex;
    private String partnerType;
    private String partnerName;
    private String effectType;
    private BigDecimal effectValue;
    private String acquireDesc;
}
