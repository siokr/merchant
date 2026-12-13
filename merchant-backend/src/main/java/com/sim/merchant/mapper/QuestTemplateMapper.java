package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.QuestTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface QuestTemplateMapper extends BaseMapper<QuestTemplate> {

    @Select("SELECT * FROM quest_template WHERE from_city_id = #{cityId} AND min_reputation <= #{reputation} ORDER BY difficulty")
    List<QuestTemplate> findAvailableByCity(@Param("cityId") Integer cityId,
                                             @Param("reputation") Integer reputation);
}
