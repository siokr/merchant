package com.sim.merchant.domain;

import lombok.Data;

@Data
public class Achievement {
    private Integer id;
    private String achieveKey;
    private String name;
    private String description;
    private String icon;
    private String category;    // trade/explore/wealth/collection
    private Integer targetValue;
}
