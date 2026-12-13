package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("quest_template")
public class QuestTemplate {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String title;
    private String description;
    private String questType;      // deliver
    private Integer goodsId;
    private String goodsName;
    private Integer fromCityId;    // 接取城市
    private Integer toCityId;      // 目标城市
    private Integer requiredQty;
    private BigDecimal rewardMoney;
    private Integer rewardReputation;
    private Integer timeLimitMin;  // 限时(分钟)
    private Integer difficulty;    // 1-3
    private Integer minReputation; // 最低声望
}
