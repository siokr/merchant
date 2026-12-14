package com.sim.merchant.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class User {
    private Integer id;
    private String username;
    /**
     * 密码哈希。
     *
     * <p>双重保险：对外统一走 {@code UserDTO}，同时用 {@code @JsonIgnore}
     * 保证将来任何地方误把实体直接返回时也不会泄露哈希。</p>
     */
    @JsonIgnore
    private String password;
    private String avatar;
    private String signature;
    private BigDecimal money;
    private Integer stamina;
    private Integer maxStamina;
    private Integer luck;
    private Integer charm;
    private Integer perception;
    private BigDecimal carryingCapacity;
    private Integer currentCityId;
    private String visitedCities;
    private String title;
    private Integer travelCount;
    private Integer maxStaminaBonus;
    private LocalDateTime createTime;

    // === 年度报告与天数系统 ===
    private Integer totalDays;           // 总消耗天数
    private Integer yearNumber;          // 当前年份（1, 2, 3...）
    private Integer yearStartDays;       // 本年度起始时的 total_days 快照
    private BigDecimal yearProfit;       // 本年度累计净利润
    private BigDecimal yearRevenue;      // 本年度总销售收入
    private BigDecimal yearCost;         // 本年度总采购成本
    private Integer yearBanditCount;     // 本年度遭遇山贼次数
    private Integer yearTravelCount;     // 本年度旅行次数
    private Integer yearQuestCount;      // 本年度完成任务数
    private Integer yearBestGoodsId;     // 本年度最畅销商品ID
    private Integer yearBestGoodsQty;    // 最畅销商品售出数量
    private BigDecimal yearBestGoodsProfit; // 最畅销商品利润
}
