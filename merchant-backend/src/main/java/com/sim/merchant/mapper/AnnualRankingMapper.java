package com.sim.merchant.mapper;

import com.sim.merchant.domain.AnnualRanking;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 年度排行榜 Mapper — upsert 策略，同一玩家同一年份只保留最高分
 */
@Mapper
public interface AnnualRankingMapper {

    @Select("SELECT * FROM annual_ranking WHERE year_number = #{yearNumber} ORDER BY rank_position ASC")
    List<AnnualRanking> findByYear(Integer yearNumber);

    @Select("SELECT * FROM annual_ranking WHERE year_number = #{yearNumber} ORDER BY rating_score DESC")
    List<AnnualRanking> findByYearOrderByScore(Integer yearNumber);

    @Select("SELECT * FROM annual_ranking WHERE user_id = #{userId} AND year_number = #{yearNumber}")
    AnnualRanking findByUserAndYear(@Param("userId") Integer userId,
                                    @Param("yearNumber") Integer yearNumber);

    @Select("SELECT DISTINCT year_number FROM annual_ranking ORDER BY year_number DESC")
    List<Integer> findDistinctYears();

    /**
     * 名人堂：各年度冠军
     */
    @Select("SELECT ar.* FROM annual_ranking ar " +
            "INNER JOIN (SELECT year_number, MAX(rating_score) AS max_score " +
            "FROM annual_ranking GROUP BY year_number) top " +
            "ON ar.year_number = top.year_number AND ar.rating_score = top.max_score " +
            "ORDER BY ar.year_number DESC")
    List<AnnualRanking> findHallOfFame();

    @Insert("INSERT INTO annual_ranking (year_number, user_id, username, avatar, rating_score, " +
            "year_profit, final_assets, rank_position, title_awarded, report_id, created_at, updated_at) " +
            "VALUES (#{yearNumber}, #{userId}, #{username}, #{avatar}, #{ratingScore}, " +
            "#{yearProfit}, #{finalAssets}, #{rankPosition}, #{titleAwarded}, #{reportId}, NOW(), NOW()) " +
            "ON DUPLICATE KEY UPDATE " +
            "rating_score = GREATEST(rating_score, VALUES(rating_score)), " +
            "year_profit = IF(VALUES(rating_score) > rating_score, VALUES(year_profit), year_profit), " +
            "final_assets = IF(VALUES(rating_score) > rating_score, VALUES(final_assets), final_assets), " +
            "title_awarded = IF(VALUES(rating_score) > rating_score, VALUES(title_awarded), title_awarded), " +
            "report_id = IF(VALUES(rating_score) > rating_score, VALUES(report_id), report_id), " +
            "updated_at = IF(VALUES(rating_score) > rating_score, NOW(), updated_at)")
    int upsert(AnnualRanking ranking);

    @Update("UPDATE annual_ranking SET rank_position = #{rankPosition} WHERE id = #{id}")
    int updateRankPosition(@Param("id") Integer id, @Param("rankPosition") int rankPosition);
}
