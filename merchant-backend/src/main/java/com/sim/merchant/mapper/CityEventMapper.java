package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.CityEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CityEventMapper extends BaseMapper<CityEvent> {

    @Select("SELECT ce.id AS id, ce.city_id AS cityId, c.name AS cityName, ce.event_type AS eventType, " +
            "ce.goods_id AS goodsId, g.name AS goodsName, " +
            "CASE WHEN ce.goods_id IS NULL THEN TRUE ELSE FALSE END AS cityWideImpact, " +
            "ce.effect_desc AS effectDesc, ce.price_multiplier AS priceMultiplier, " +
            "ce.start_time AS startTime, ce.end_time AS endTime " +
            "FROM city_event ce " +
            "JOIN city c ON ce.city_id = c.id " +
            "LEFT JOIN goods g ON ce.goods_id = g.id " +
            "WHERE ce.city_id = #{cityId} AND ce.end_time > NOW() " +
            "ORDER BY ce.start_time DESC")
    List<CityEvent> findActiveByCity(@Param("cityId") Integer cityId);

    @Select("SELECT ce.id AS id, ce.city_id AS cityId, c.name AS cityName, ce.event_type AS eventType, " +
            "ce.goods_id AS goodsId, g.name AS goodsName, " +
            "CASE WHEN ce.goods_id IS NULL THEN TRUE ELSE FALSE END AS cityWideImpact, " +
            "ce.effect_desc AS effectDesc, ce.price_multiplier AS priceMultiplier, " +
            "ce.start_time AS startTime, ce.end_time AS endTime " +
            "FROM city_event ce " +
            "JOIN city c ON ce.city_id = c.id " +
            "LEFT JOIN goods g ON ce.goods_id = g.id " +
            "WHERE ce.end_time > NOW() ORDER BY ce.start_time DESC")
    List<CityEvent> findAllActive();
}
