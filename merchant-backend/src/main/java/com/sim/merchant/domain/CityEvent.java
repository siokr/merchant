package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CityEvent {
    private Integer id;
    private Integer cityId;
    private String cityName;
    private String eventType;     // 英文代码：festival / famine / blockade / ...
    /** 事件类型的中文名称，由 MarketService 返回前填充，不落库 */
    @TableField(exist = false)
    private String typeLabel;
    private Integer goodsId;       // 可选，影响特定商品
    private String goodsName;
    private Boolean cityWideImpact;
    private String effectDesc;
    private BigDecimal priceMultiplier;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
