package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.TavernIntel;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface TavernIntelMapper extends BaseMapper<TavernIntel> {

    @Select("SELECT ti.id, ti.user_id AS userId, ti.city_id AS cityId, ti.goods_id AS goodsId, " +
            "ti.batch_id AS batchId, ti.source_type AS sourceType, " +
            "ti.buy_price AS buyPrice, ti.sell_price AS sellPrice, ti.reliability, " +
            "ti.expires_at AS expiresAt, ti.created_at AS createdAt, " +
            "c.name AS city_name, g.name AS goods_name " +
            "FROM tavern_intel ti " +
            "JOIN city c ON ti.city_id = c.id " +
            "JOIN goods g ON ti.goods_id = g.id " +
            "WHERE ti.user_id = #{userId} AND ti.expires_at > #{now} " +
            "ORDER BY ti.expires_at DESC, ti.batch_id DESC, ti.city_id ASC, ti.goods_id ASC")
    List<Map<String, Object>> findValidByUserIdAt(@Param("userId") Integer userId,
                                                  @Param("now") LocalDateTime now);

    default List<Map<String, Object>> findValidByUserId(Integer userId) {
        return findValidByUserIdAt(userId, LocalDateTime.now());
    }

    @Insert("INSERT INTO tavern_intel (user_id, batch_id, source_type, city_id, goods_id, buy_price, sell_price, reliability, expires_at) " +
            "VALUES (#{userId}, #{batchId}, #{sourceType}, #{cityId}, #{goodsId}, #{buyPrice}, #{sellPrice}, #{reliability}, #{expiresAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TavernIntel intel);

    @Delete("DELETE FROM tavern_intel WHERE user_id = #{userId} AND expires_at < #{now}")
    int deleteExpiredBefore(@Param("userId") Integer userId,
                            @Param("now") LocalDateTime now);

    default int deleteExpired(Integer userId) {
        return deleteExpiredBefore(userId, LocalDateTime.now());
    }

    /** 统计今日打探次数（用于免费次数限制） */
    @Select("SELECT COUNT(*) FROM tavern_intel WHERE user_id = #{userId} " +
            "AND created_at >= #{todayStart} AND created_at < #{tomorrowStart}")
    int countByUserIdBetween(@Param("userId") Integer userId,
                             @Param("todayStart") LocalDateTime todayStart,
                             @Param("tomorrowStart") LocalDateTime tomorrowStart);

    default int countTodayByUserId(Integer userId) {
        LocalDate today = LocalDate.now();
        return countByUserIdBetween(userId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    /**
     * 仅统计免费普通打探的动作批次。
     * 兼容历史数据：早期记录可能没有 batch_id，且 source_type 可能是旧值 price_inquiry 或 NULL。
     * 对这类旧记录退化为按单行 id 去重计数，避免迁移前数据把多次免费动作漏算为 0。
     */
    @Select("SELECT COUNT(DISTINCT batch_id) FROM tavern_intel " +
            "WHERE user_id = #{userId} " +
            "AND created_at >= #{todayStart} AND created_at < #{tomorrowStart} " +
            "AND batch_id IS NOT NULL " +
            "AND (source_type = 'free' OR source_type = 'price_inquiry' OR source_type IS NULL)")
    int countTodayFreeInquiryDistinctBatches(@Param("userId") Integer userId,
                                             @Param("todayStart") LocalDateTime todayStart,
                                             @Param("tomorrowStart") LocalDateTime tomorrowStart);

    @Select("SELECT COUNT(*) FROM tavern_intel " +
            "WHERE user_id = #{userId} " +
            "AND created_at >= #{todayStart} AND created_at < #{tomorrowStart} " +
            "AND batch_id IS NULL " +
            "AND (source_type = 'free' OR source_type = 'price_inquiry' OR source_type IS NULL)")
    int countTodayLegacyFreeInquiryRows(@Param("userId") Integer userId,
                                        @Param("todayStart") LocalDateTime todayStart,
                                        @Param("tomorrowStart") LocalDateTime tomorrowStart);

    default int countTodayFreeInquiryBatchesByUserId(Integer userId,
                                                     LocalDateTime todayStart,
                                                     LocalDateTime tomorrowStart) {
        return countTodayFreeInquiryDistinctBatches(userId, todayStart, tomorrowStart)
                + countTodayLegacyFreeInquiryRows(userId, todayStart, tomorrowStart);
    }
}
