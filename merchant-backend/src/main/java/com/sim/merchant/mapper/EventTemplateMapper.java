package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.EventTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EventTemplateMapper extends BaseMapper<EventTemplate> {

    @Select("SELECT * FROM event_template " +
            "WHERE route_danger_min <= #{dangerLevel} " +
            "AND min_perception <= #{perception} " +
            "ORDER BY RAND() LIMIT 1")
    EventTemplate findMatchingEvent(@Param("dangerLevel") Integer dangerLevel,
                                     @Param("perception") Integer perception);

    @Select("SELECT * FROM event_template " +
            "WHERE route_danger_min <= #{dangerLevel} " +
            "AND min_perception <= #{perception}")
    List<EventTemplate> findAllMatchingEvents(@Param("dangerLevel") Integer dangerLevel,
                                               @Param("perception") Integer perception);
}
