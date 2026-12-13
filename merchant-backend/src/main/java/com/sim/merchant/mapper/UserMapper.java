package com.sim.merchant.mapper;

import com.sim.merchant.domain.User;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {

    @Select("SELECT id, username, avatar, signature, money, stamina, max_stamina, " +
            "luck, charm, perception, carrying_capacity, current_city_id, create_time " +
            "FROM m_user WHERE username = #{username} AND password = #{password}")
    @Deprecated // 2026-06-20 P3: 改为 BCrypt 验证，请用 findByUsername + 外部比对
    User login(User user);

    /** 仅按用户名查询（密码在 Service 层 BCrypt 验证） */
    @Select("SELECT id, username, password, avatar, signature, money, stamina, max_stamina, " +
            "luck, charm, perception, carrying_capacity, current_city_id, " +
            "visited_cities, title, travel_count, max_stamina_bonus, create_time, " +
            "total_days, year_number, year_start_days, year_profit, year_revenue, year_cost, " +
            "year_bandit_count, year_travel_count, year_quest_count, " +
            "year_best_goods_id, year_best_goods_qty, year_best_goods_profit " +
            "FROM m_user WHERE username = #{username}")
    User findByUsername(@Param("username") String username);

    @Select("SELECT id, username, avatar, signature, money, stamina, max_stamina, " +
            "luck, charm, perception, carrying_capacity, current_city_id, " +
            "visited_cities, title, travel_count, max_stamina_bonus, create_time, " +
            "total_days, year_number, year_start_days, year_profit, year_revenue, year_cost, " +
            "year_bandit_count, year_travel_count, year_quest_count, " +
            "year_best_goods_id, year_best_goods_qty, year_best_goods_profit " +
            "FROM m_user WHERE id = #{id}")
    User findUserById(Integer id);

    @Select("SELECT COUNT(*) FROM m_user WHERE username = #{username}")
    int existsByUsername(@Param("username") String username);

    @Insert("INSERT INTO m_user(username, password, avatar, signature, money, stamina, " +
            "max_stamina, luck, charm, perception, carrying_capacity, current_city_id, create_time) " +
            "VALUES(#{username}, #{password}, #{avatar}, #{signature}, #{money}, #{stamina}, " +
            "#{maxStamina}, #{luck}, #{charm}, #{perception}, #{carryingCapacity}, #{currentCityId}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(User user);

    @Update({ "<script>",
            "UPDATE m_user",
            "<set>",
            "<if test='username != null and username != \"\"'>username = #{username},</if>",
            "<if test='password != null and password != \"\"'>password = #{password},</if>",
            "<if test='avatar != null and avatar != \"\"'>avatar = #{avatar},</if>",
            "<if test='signature != null and signature != \"\"'>signature = #{signature},</if>",
            "<if test='money != null'>money = #{money},</if>",
            "<if test='stamina != null'>stamina = #{stamina},</if>",
            "<if test='luck != null'>luck = #{luck},</if>",
            "<if test='charm != null'>charm = #{charm},</if>",
            "<if test='perception != null'>perception = #{perception},</if>",
            "<if test='carryingCapacity != null'>carrying_capacity = #{carryingCapacity},</if>",
            "<if test='currentCityId != null'>current_city_id = #{currentCityId},</if>",
            "<if test='visitedCities != null'>visited_cities = #{visitedCities},</if>",
            "<if test='title != null'>title = #{title},</if>",
            "<if test='travelCount != null'>travel_count = #{travelCount},</if>",
            "<if test='maxStaminaBonus != null'>max_stamina_bonus = #{maxStaminaBonus},</if>",
            "<if test='totalDays != null'>total_days = #{totalDays},</if>",
            "<if test='yearNumber != null'>year_number = #{yearNumber},</if>",
            "<if test='yearStartDays != null'>year_start_days = #{yearStartDays},</if>",
            "<if test='yearProfit != null'>year_profit = #{yearProfit},</if>",
            "<if test='yearRevenue != null'>year_revenue = #{yearRevenue},</if>",
            "<if test='yearCost != null'>year_cost = #{yearCost},</if>",
            "<if test='yearBanditCount != null'>year_bandit_count = #{yearBanditCount},</if>",
            "<if test='yearTravelCount != null'>year_travel_count = #{yearTravelCount},</if>",
            "<if test='yearQuestCount != null'>year_quest_count = #{yearQuestCount},</if>",
            "<if test='yearBestGoodsId != null'>year_best_goods_id = #{yearBestGoodsId},</if>",
            "<if test='yearBestGoodsQty != null'>year_best_goods_qty = #{yearBestGoodsQty},</if>",
            "<if test='yearBestGoodsProfit != null'>year_best_goods_profit = #{yearBestGoodsProfit},</if>",
            "</set>",
            "WHERE id = #{id}",
            "</script>" })
    int updateUser(User user);

    @Update("UPDATE m_user SET money = #{money}, stamina = #{stamina}, luck = #{luck}, " +
            "current_city_id = #{currentCityId} WHERE id = #{id}")
    int updateGameStats(User user);

    @Select("SELECT id, username, avatar, money, signature FROM m_user ORDER BY money DESC LIMIT 10")
    List<User> findRichList();

    @Select("SELECT u.id, u.username, u.avatar, u.signature, " +
            "u.title, COUNT(pa.id) AS achieve_count " +
            "FROM m_user u LEFT JOIN player_achievement pa ON u.id = pa.user_id AND pa.completed = 1 " +
            "GROUP BY u.id ORDER BY achieve_count DESC LIMIT 50")
    List<Map<String, Object>> findAchieveRank();

    @Select("SELECT u.id, u.username, u.avatar, u.signature, u.title, " +
            "u.visited_cities, u.travel_count " +
            "FROM m_user u ORDER BY u.travel_count DESC LIMIT 50")
    List<Map<String, Object>> findTravelRank();
}
