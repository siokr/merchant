package com.sim.merchant.domain.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class PlayerStatsDTO {
    // 基础属性
    private BigDecimal money;
    private Integer stamina;
    private Integer maxStamina;
    private Integer luck;
    private Integer charm;
    private Integer perception;
    private BigDecimal carryingCapacity;

    // 聚合有效值
    private BigDecimal effectiveCarryingCapacity;
    private BigDecimal effectiveCharm;
    private Integer effectiveLuck;
    private BigDecimal guardBonus;
    private BigDecimal qualityBonus;
    private BigDecimal tradeBonus;
    private BigDecimal cargoBonus;

    // 城市
    private Integer currentCityId;
    private String currentCityName;

    // RPG属性
    private String title;
    private Integer travelCount;

    // 当前负重 (已使用的)
    private BigDecimal usedCapacity;

    // === 年度报告与天数系统 ===
    private Integer totalDays;
    private Integer yearNumber;
    private Integer yearStartDays;
    private Integer daysUntilSettlement;     // 距下次年度结算剩余天数

    // 属性来源明细
    private List<BonusDetail> cargoDetails;
    private List<BonusDetail> tradeDetails;
    private List<BonusDetail> guardDetails;

    @Data
    public static class BonusDetail {
        private String sourceName;   // 伙伴名或道具名
        private String sourceType;   // "partner" / "item"
        private BigDecimal effectValue;
    }
}
