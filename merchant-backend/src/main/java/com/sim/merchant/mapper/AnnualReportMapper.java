package com.sim.merchant.mapper;

import com.sim.merchant.domain.AnnualReport;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 年度报告 Mapper — 不可变历史记录
 */
@Mapper
public interface AnnualReportMapper {

    @Insert("INSERT INTO annual_report (user_id, username, avatar, year_number, year_days, " +
            "year_profit, year_revenue, year_cost, bandit_count, travel_count, quest_count, " +
            "best_goods_id, best_goods_name, best_goods_qty, best_goods_profit, " +
            "final_assets, total_days, rating_score, title_awarded, created_at) " +
            "VALUES (#{userId}, #{username}, #{avatar}, #{yearNumber}, #{yearDays}, " +
            "#{yearProfit}, #{yearRevenue}, #{yearCost}, #{banditCount}, #{travelCount}, #{questCount}, " +
            "#{bestGoodsId}, #{bestGoodsName}, #{bestGoodsQty}, #{bestGoodsProfit}, " +
            "#{finalAssets}, #{totalDays}, #{ratingScore}, #{titleAwarded}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AnnualReport report);

    @Select("SELECT * FROM annual_report WHERE user_id = #{userId} ORDER BY year_number DESC")
    List<AnnualReport> findByUserId(Integer userId);

    @Select("SELECT * FROM annual_report WHERE user_id = #{userId} AND year_number = #{yearNumber}")
    AnnualReport findByUserAndYear(@Param("userId") Integer userId,
                                   @Param("yearNumber") Integer yearNumber);

    @Select("SELECT * FROM annual_report WHERE user_id = #{userId} ORDER BY year_number DESC LIMIT 1")
    AnnualReport findLatestByUserId(Integer userId);

    @Select("SELECT * FROM annual_report ORDER BY rating_score DESC LIMIT 50")
    List<AnnualReport> findTopRatings();
}
