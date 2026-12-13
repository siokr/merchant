package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.Achievement;
import com.sim.merchant.domain.PlayerAchievement;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AchievementMapper extends BaseMapper<Achievement> {

    @Select("SELECT * FROM achievement ORDER BY category, id")
    List<Achievement> findAll();

    @Select("SELECT * FROM player_achievement WHERE user_id = #{userId}")
    List<PlayerAchievement> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT * FROM player_achievement WHERE user_id = #{userId} AND achieve_id = #{achieveId}")
    PlayerAchievement findByUserAndAchieve(@Param("userId") Integer userId,
                                           @Param("achieveId") Integer achieveId);

    @Insert("INSERT INTO player_achievement (user_id, achieve_id, progress, completed) " +
            "VALUES (#{userId}, #{achieveId}, #{progress}, #{completed})")
    int insertPlayerAchievement(PlayerAchievement pa);

    @Update("UPDATE player_achievement SET progress = #{progress}, completed = #{completed}, " +
            "completed_at = #{completedAt} WHERE id = #{id}")
    int updatePlayerAchievement(PlayerAchievement pa);

    @Select("SELECT COUNT(*) FROM player_achievement WHERE user_id = #{userId} AND completed = 1")
    int countCompleted(@Param("userId") Integer userId);
}
