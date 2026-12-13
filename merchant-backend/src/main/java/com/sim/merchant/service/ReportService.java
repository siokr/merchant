package com.sim.merchant.service;

import com.sim.merchant.domain.AnnualRanking;
import com.sim.merchant.domain.AnnualReport;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.AnnualRankingMapper;
import com.sim.merchant.mapper.AnnualReportMapper;
import com.sim.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final UserMapper userMapper;
    private final AnnualReportMapper reportMapper;
    private final AnnualRankingMapper rankingMapper;

    /**
     * 增加天数 — 唯一入口，自动检测年度结算
     * @param userId 玩家ID
     * @param days  消耗天数
     * @return 触发的结算年份列表（空=未触发）
     */
    @Transactional
    public List<Integer> addDays(Integer userId, int days) {
        User user = userMapper.findUserById(userId);
        int oldTotal = user.getTotalDays() != null ? user.getTotalDays() : 0;
        int newTotal = oldTotal + days;

        // 更新总天数
        User update = new User();
        update.setId(userId);
        update.setTotalDays(newTotal);
        userMapper.updateUser(update);

        // 检测跨年（支持一次增加跨越多个年份边界）
        List<Integer> settledYears = new ArrayList<>();
        int oldYear = oldTotal > 0 ? (oldTotal - 1) / 360 + 1 : 1;
        int newYear = newTotal > 0 ? (newTotal - 1) / 360 + 1 : 1;

        for (int y = oldYear; y < newYear; y++) {
            settleAnnualReport(userId, y);
            settledYears.add(y);
        }

        return settledYears;
    }

    /**
     * 年度结算 — 生成报告、重置年度字段、更新排行榜
     */
    @Transactional
    public AnnualReport settleAnnualReport(Integer userId, Integer completedYear) {
        User user = userMapper.findUserById(userId);

        // 计算本年度消耗天数
        int yearStartDays = user.getYearStartDays() != null ? user.getYearStartDays() : 0;
        int yearDays = Math.min(user.getTotalDays() != null ? user.getTotalDays() : 0, completedYear * 360) - yearStartDays;
        yearDays = Math.max(1, yearDays); // 至少1天，防止除以0

        // 读取年度统计数据
        BigDecimal yearProfit = nvl(user.getYearProfit());
        BigDecimal yearRevenue = nvl(user.getYearRevenue());
        BigDecimal yearCost = nvl(user.getYearCost());
        int banditCount = user.getYearBanditCount() != null ? user.getYearBanditCount() : 0;
        int travelCount = user.getYearTravelCount() != null ? user.getYearTravelCount() : 0;
        int questCount = user.getYearQuestCount() != null ? user.getYearQuestCount() : 0;
        BigDecimal finalAssets = nvl(user.getMoney());

        // 计算PVP积分
        BigDecimal ratingScore = calcRatingScore(yearProfit, yearDays, completedYear);

        // 生成年度称号（初步，排行榜刷新时可能调整）
        String titleAwarded = determineTitle(ratingScore);

        // 构建年度报告
        AnnualReport report = new AnnualReport();
        report.setUserId(userId);
        report.setUsername(user.getUsername());
        report.setAvatar(user.getAvatar());
        report.setYearNumber(completedYear);
        report.setYearDays(yearDays);
        report.setYearProfit(yearProfit);
        report.setYearRevenue(yearRevenue);
        report.setYearCost(yearCost);
        report.setBanditCount(banditCount);
        report.setTravelCount(travelCount);
        report.setQuestCount(questCount);
        report.setBestGoodsId(user.getYearBestGoodsId());
        report.setBestGoodsName(getGoodsName(user.getYearBestGoodsId()));
        report.setBestGoodsQty(user.getYearBestGoodsQty() != null ? user.getYearBestGoodsQty() : 0);
        report.setBestGoodsProfit(nvl(user.getYearBestGoodsProfit()));
        report.setFinalAssets(finalAssets);
        report.setTotalDays(user.getTotalDays());
        report.setRatingScore(ratingScore);
        report.setTitleAwarded(titleAwarded);
        reportMapper.insert(report);

        // Upsert 排行榜
        AnnualRanking ranking = new AnnualRanking();
        ranking.setYearNumber(completedYear);
        ranking.setUserId(userId);
        ranking.setUsername(user.getUsername());
        ranking.setAvatar(user.getAvatar());
        ranking.setRatingScore(ratingScore);
        ranking.setYearProfit(yearProfit);
        ranking.setFinalAssets(finalAssets);
        ranking.setTitleAwarded(titleAwarded);
        ranking.setReportId(report.getId());
        rankingMapper.upsert(ranking);

        // 刷新该年度排行榜名次
        refreshRankPositions(completedYear);

        // 重置 User 年度字段，准备新年
        User reset = new User();
        reset.setId(userId);
        reset.setYearProfit(BigDecimal.ZERO);
        reset.setYearRevenue(BigDecimal.ZERO);
        reset.setYearCost(BigDecimal.ZERO);
        reset.setYearBanditCount(0);
        reset.setYearTravelCount(0);
        reset.setYearQuestCount(0);
        reset.setYearBestGoodsId(null);
        reset.setYearBestGoodsQty(0);
        reset.setYearBestGoodsProfit(BigDecimal.ZERO);
        reset.setYearNumber(completedYear + 1);
        reset.setYearStartDays(completedYear * 360);
        userMapper.updateUser(reset);

        return report;
    }

    // ==================== 查询方法 ====================

    /** 我的年度报告列表 */
    public List<AnnualReport> getMyReports(Integer userId) {
        return reportMapper.findByUserId(userId);
    }

    /** 最新一次结算报告（前端弹窗用） */
    public AnnualReport getLatestReport(Integer userId) {
        return reportMapper.findLatestByUserId(userId);
    }

    /** 指定年份报告详情 */
    public AnnualReport getReportByYear(Integer userId, Integer yearNumber) {
        return reportMapper.findByUserAndYear(userId, yearNumber);
    }

    /** 排行榜 */
    public List<AnnualRanking> getRanking(Integer yearNumber) {
        if (yearNumber == null) {
            // 默认最新年份
            List<Integer> years = rankingMapper.findDistinctYears();
            if (years.isEmpty()) return List.of();
            yearNumber = years.get(0);
        }
        // 先刷新名次再返回
        return refreshRankPositions(yearNumber);
    }

    /** 名人堂（各年冠军） */
    public List<AnnualRanking> getHallOfFame() {
        return rankingMapper.findHallOfFame();
    }

    /** 所有有效年份 */
    public List<Integer> getAvailableYears() {
        return rankingMapper.findDistinctYears();
    }

    // ==================== 内部方法 ====================

    /**
     * PVP 积分计算
     * 公式: (yearProfit / yearDays) * 100 * maturityFactor
     */
    private BigDecimal calcRatingScore(BigDecimal yearProfit, int yearDays, int yearNumber) {
        if (yearProfit.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;

        double rawEfficiency = yearProfit.doubleValue() / yearDays;
        double factor = maturityFactor(yearNumber);
        double score = rawEfficiency * 100.0 * factor;

        return BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 成熟度系数 — 高年份玩家系数递减，保证跨年竞技公平性
     * Year1=1.0, Year2=0.847, Year3=0.735, Year4=0.649, Year5=0.581, Year7+≥0.52
     */
    private double maturityFactor(int yearNumber) {
        double factor = 1.0 / (1.0 + 0.18 * (yearNumber - 1));
        return Math.max(0.52, factor);
    }

    /**
     * 根据积分初步判定年度称号
     */
    private String determineTitle(BigDecimal score) {
        double s = score.doubleValue();
        if (s >= 8000) return "年度商王";
        if (s >= 5000) return "金算盘";
        if (s >= 2500) return "银驼铃";
        if (s >= 1000) return "铜账本";
        return "行脚商人";
    }

    /**
     * 刷新某年度排行榜名次（按 rating_score DESC）
     */
    private List<AnnualRanking> refreshRankPositions(Integer yearNumber) {
        List<AnnualRanking> list = rankingMapper.findByYearOrderByScore(yearNumber);
        int rank = 0;
        BigDecimal prevScore = null;
        for (int i = 0; i < list.size(); i++) {
            AnnualRanking r = list.get(i);
            if (prevScore == null || r.getRatingScore().compareTo(prevScore) != 0) {
                rank = i + 1;
            }
            r.setRankPosition(rank);
            prevScore = r.getRatingScore();

            // 根据实际排名修正称号
            if (rank == 1) {
                r.setTitleAwarded("年度商王");
            } else if (rank <= 5) {
                r.setTitleAwarded("金算盘");
            } else if (rank <= 20) {
                r.setTitleAwarded("银驼铃");
            } else if (rank <= 50) {
                r.setTitleAwarded("铜账本");
            } else {
                r.setTitleAwarded("行脚商人");
            }

            rankingMapper.updateRankPosition(r.getId(), r.getRankPosition());
        }
        return list;
    }

    private BigDecimal nvl(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private String getGoodsName(Integer goodsId) {
        if (goodsId == null) return "无";
        return switch (goodsId) {
            case 1 -> "大米"; case 2 -> "丝绸"; case 3 -> "铁器";
            case 4 -> "玉石"; case 5 -> "香料"; case 6 -> "药材";
            default -> "未知商品";
        };
    }
}
