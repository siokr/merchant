package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.PlayerPartner;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface PlayerPartnerMapper extends BaseMapper<PlayerPartner> {

    @Select("SELECT * FROM player_partner WHERE user_id = #{userId} ORDER BY slot_index")
    List<PlayerPartner> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT COALESCE(SUM(effect_value), 0) FROM player_partner " +
            "WHERE user_id = #{userId} AND effect_type = #{effectType}")
    BigDecimal sumEffectByType(@Param("userId") Integer userId,
                               @Param("effectType") String effectType);

    @Select("SELECT * FROM player_partner WHERE user_id = #{userId} AND slot_index = #{slotIndex}")
    PlayerPartner findBySlot(@Param("userId") Integer userId, @Param("slotIndex") Integer slotIndex);
}
