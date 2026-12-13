package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.PlayerGoods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface PlayerGoodsMapper extends BaseMapper<PlayerGoods> {

    /**
     * 背包明细。
     *
     * <p>{@code bought_at_city_id} 在 schema 中允许为 NULL，因此这里必须是
     * LEFT JOIN —— 使用 INNER JOIN 会让「来源城市为空」的货物从背包中静默消失。</p>
     */
    @Select("SELECT pg.*, g.name AS goods_name, g.category, g.weight, g.fragility, g.legality, " +
            "COALESCE(c.name, '未知') AS bought_city_name, cgp.sell_price AS current_sell_price " +
            "FROM player_goods pg " +
            "JOIN goods g ON pg.goods_id = g.id " +
            "LEFT JOIN city c ON pg.bought_at_city_id = c.id " +
            "LEFT JOIN city_goods_price cgp ON cgp.goods_id = g.id AND cgp.city_id = #{currentCityId} " +
            "WHERE pg.user_id = #{userId}")
    List<Map<String, Object>> findPlayerGoodsWithDetail(@Param("userId") Integer userId,
                                                         @Param("currentCityId") Integer currentCityId);

    @Select("SELECT pg.*, g.name AS goods_name, g.weight, g.fragility " +
            "FROM player_goods pg JOIN goods g ON pg.goods_id = g.id " +
            "WHERE pg.user_id = #{userId}")
    List<Map<String, Object>> findPlayerGoodsForEvent(@Param("userId") Integer userId);

    /**
     * 条件扣减：{@code quantity >= #{qty}} 保证持有量不会被扣成负数。
     * 返回 0 表示未扣减（持有量不足或并发竞争），调用方必须检查。
     */
    @Update("UPDATE player_goods SET quantity = quantity - #{qty} WHERE id = #{id} AND quantity >= #{qty}")
    int reduceQuantity(@Param("id") Integer id, @Param("qty") Integer qty);
}
