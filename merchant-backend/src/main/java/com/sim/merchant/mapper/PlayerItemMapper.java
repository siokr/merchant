package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.PlayerItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface PlayerItemMapper extends BaseMapper<PlayerItem> {

    @Select("SELECT * FROM player_item WHERE user_id = #{userId} ORDER BY slot_index")
    List<PlayerItem> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT COALESCE(SUM(effect_value * quantity), 0) FROM player_item " +
            "WHERE user_id = #{userId} AND effect_type = #{effectType} AND is_consumable = 0")
    BigDecimal sumEquipEffectByType(@Param("userId") Integer userId,
                                    @Param("effectType") String effectType);

    /**
     * 条件扣减：{@code quantity >= #{qty}} 保证数量不会被扣成负数。
     * 返回 0 表示未扣减（数量不足或并发竞争），调用方必须检查。
     */
    @Update("UPDATE player_item SET quantity = quantity - #{qty} WHERE id = #{id} AND quantity >= #{qty}")
    int reduceQuantity(@Param("id") Integer id, @Param("qty") Integer qty);
}
