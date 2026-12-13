package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.Route;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RouteMapper extends BaseMapper<Route> {

    @Select("SELECT r.*, fc.name AS from_city_name, fc.region AS from_city_region, " +
            "tc.name AS to_city_name, tc.region AS to_city_region " +
            "FROM route r " +
            "JOIN city fc ON r.from_city_id = fc.id " +
            "JOIN city tc ON r.to_city_id = tc.id " +
            "WHERE r.from_city_id = #{cityId}")
    List<Map<String, Object>> findRoutesFromCity(@Param("cityId") Integer cityId);

    @Select("SELECT * FROM route WHERE id = #{id}")
    Route findById(@Param("id") Integer id);
}
