package com.sim.merchant.domain;

import lombok.Data;

@Data
public class EventTemplate {
    private Integer id;
    private String name;
    private String type; // positive, negative, neutral
    private String descriptionTpl;
    private String descriptionTpl2;
    private String descriptionTpl3;
    private String effectFormula; // JSON string
    private Integer minPerception;
    private Integer routeDangerMin;
    private String imgUrlType;
    // 二选一
    private Integer hasChoice;
    private String choiceALabel;
    private String choiceAFormula;
    private String choiceBLabel;
    private String choiceBFormula;
    // 商品联动
    private Integer requiredGoodsId;
}
