package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("player_quest")
public class PlayerQuest {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer questTemplateId;
    private String questType;
    private Integer goodsId;
    private String goodsName;
    private Integer fromCityId;
    private Integer toCityId;
    private Integer requiredQty;
    private BigDecimal rewardPerUnit;
    private BigDecimal bonusReward;
    private String status;          // active/completed/expired
    private Integer progress;       // 已交付数量
    private LocalDateTime acceptedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
