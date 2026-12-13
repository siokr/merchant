package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.PlayerEventChainProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PlayerEventChainProgressMapper extends BaseMapper<PlayerEventChainProgress> {

    @Select("SELECT * FROM player_event_chain_progress WHERE user_id = #{userId}")
    List<PlayerEventChainProgress> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM player_event_chain_progress WHERE user_id = #{userId} AND chain_key = #{chainKey}")
    PlayerEventChainProgress findByUserAndChain(@Param("userId") Integer userId,
                                                 @Param("chainKey") String chainKey);
}
