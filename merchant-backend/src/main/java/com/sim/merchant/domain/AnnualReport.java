package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 年度商旅报告 — 每次年度结算生成一份，不可变历史记录
 */
@Data
public class AnnualReport {
    private Integer id;
    private Integer userId;
    private String username;
    private String avatar;
    private Integer yearNumber;          // 玩家生涯第几年
    private Integer yearDays;            // 本年度消耗天数（≈360）
    private BigDecimal yearProfit;       // 年度净利润
    private BigDecimal yearRevenue;      // 年度总收入
    private BigDecimal yearCost;         // 年度总成本
    private Integer banditCount;         // 遭遇山贼次数
    private Integer travelCount;         // 旅行次数
    private Integer questCount;          // 完成任务数
    private Integer bestGoodsId;
    private String bestGoodsName;        // 最畅销商品名
    private Integer bestGoodsQty;
    private BigDecimal bestGoodsProfit;
    private BigDecimal finalAssets;      // 结算时总资产
    private Integer totalDays;           // 结算时累计总天数
    private BigDecimal ratingScore;      // PVP积分
    private String titleAwarded;         // 年度称号
    private LocalDateTime createdAt;
}
