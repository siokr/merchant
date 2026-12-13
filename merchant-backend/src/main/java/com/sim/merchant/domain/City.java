package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

@Data
public class City {
    private Integer id;
    private String name;
    private String description;
    private String region;
    @TableField(exist = false)
    private String economicTag;
    @TableField(exist = false)
    private String specialty;
    @TableField(exist = false)
    private String descriptionLong;
}
