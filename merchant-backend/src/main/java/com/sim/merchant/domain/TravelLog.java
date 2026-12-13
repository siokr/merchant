package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TravelLog {
    private Integer id;
    private Integer userId;
    private Integer fromCityId;
    private Integer toCityId;
    private Integer routeId;
    private Integer eventId;
    private String eventDesc;
    private String imgUrl;
    private BigDecimal profit;
    private BigDecimal balanceSnapshot;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String fromCityName;
    @TableField(exist = false)
    private String toCityName;
    @TableField(exist = false)
    private BigDecimal displayProfit;

    private Boolean hasChoice;
    private String choiceALabel;
    private String choiceBLabel;
    private String choiceAFormula;
    private String choiceBFormula;
    private Boolean choicePending; // 是否等待玩家选择
}
