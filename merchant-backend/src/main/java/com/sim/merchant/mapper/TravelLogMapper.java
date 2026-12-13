package com.sim.merchant.mapper;

import com.sim.merchant.domain.TravelLog;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface TravelLogMapper {

    @Insert("INSERT INTO travel_log(user_id, from_city_id, to_city_id, route_id, event_id, " +
            "event_desc, img_url, profit, balance_snapshot, " +
            "has_choice, choice_a_label, choice_b_label, choice_a_formula, choice_b_formula, choice_pending, " +
            "create_time) " +
            "VALUES(#{userId}, #{fromCityId}, #{toCityId}, #{routeId}, #{eventId}, " +
            "#{eventDesc}, #{imgUrl}, #{profit}, #{balanceSnapshot}, " +
            "#{hasChoice}, #{choiceALabel}, #{choiceBLabel}, #{choiceAFormula}, #{choiceBFormula}, #{choicePending}, " +
            "NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TravelLog log);

    @Select("SELECT tl.*, fc.name AS from_city_name, tc.name AS to_city_name " +
            "FROM travel_log tl " +
            "LEFT JOIN city fc ON tl.from_city_id = fc.id " +
            "LEFT JOIN city tc ON tl.to_city_id = tc.id " +
            "WHERE tl.user_id = #{userId} ORDER BY tl.create_time DESC")
    List<TravelLog> findLogsByUserId(@Param("userId") Integer userId);

    @Select("SELECT tl.*, fc.name AS from_city_name, tc.name AS to_city_name " +
            "FROM travel_log tl " +
            "LEFT JOIN city fc ON tl.from_city_id = fc.id " +
            "LEFT JOIN city tc ON tl.to_city_id = tc.id " +
            "WHERE tl.id = #{id}")
    TravelLog selectById(@Param("id") Integer id);

    @Update("UPDATE travel_log SET event_desc = #{eventDesc}, profit = #{profit}, " +
            "balance_snapshot = #{balanceSnapshot}, choice_pending = #{choicePending} " +
            "WHERE id = #{id}")
    int updateById(TravelLog log);
}
