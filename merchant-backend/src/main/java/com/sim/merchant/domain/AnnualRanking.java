package com.sim.merchant.domain;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 年度排行榜 — 每个玩家每年只保留最高分记录（upsert）
 */
@Data
public class AnnualRanking {
    private Integer id;
    private Integer yearNumber;
    private Integer userId;
    private String username;
    private String avatar;
    private BigDecimal ratingScore;
    private BigDecimal yearProfit;
    private BigDecimal finalAssets;
    private Integer rankPosition;
    private String titleAwarded;
    private Integer reportId;            // 关联 annual_report.id
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
