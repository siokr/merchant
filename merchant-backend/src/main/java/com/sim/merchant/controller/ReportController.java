package com.sim.merchant.controller;

import com.sim.merchant.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 年度报告与异步PVP排行榜
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /**
     * 我的年度报告历史列表
     */
    @GetMapping("/report/my")
    public Result getMyReports(@RequestAttribute Integer userId) {
        return Result.success(reportService.getMyReports(userId));
    }

    /**
     * 查看某年详细报告
     */
    @GetMapping("/report/my/{yearNumber}")
    public Result getReportByYear(@RequestAttribute Integer userId,
                                  @PathVariable Integer yearNumber) {
        var report = reportService.getReportByYear(userId, yearNumber);
        if (report == null) return Result.fail("该年度报告不存在");
        return Result.success(report);
    }

    /**
     * 最新一次结算报告（前端弹窗用）
     */
    @GetMapping("/report/latest")
    public Result getLatestReport(@RequestAttribute Integer userId) {
        var report = reportService.getLatestReport(userId);
        return Result.success(report); // null = 尚无结算
    }

    /**
     * 排行榜（默认最新年份）
     */
    @GetMapping("/ranking")
    public Result getRanking(@RequestParam(required = false) Integer year) {
        return Result.success(reportService.getRanking(year));
    }

    /**
     * 名人堂（各年度冠军）
     */
    @GetMapping("/ranking/hall-of-fame")
    public Result getHallOfFame() {
        return Result.success(reportService.getHallOfFame());
    }

    /**
     * 可查询的年份列表
     */
    @GetMapping("/ranking/years")
    public Result getAvailableYears() {
        return Result.success(reportService.getAvailableYears());
    }

    /**
     * 手动触发年度结算（调试/测试用，后续可加权限限制）
     */
    @PostMapping("/report/settle")
    public Result manualSettle(@RequestAttribute Integer userId) {
        try {
            var user = reportService.getMyReports(userId);
            int nextYear = (user != null && !user.isEmpty()) ? user.get(0).getYearNumber() + 1 : 1;
            var report = reportService.settleAnnualReport(userId, nextYear);
            return Result.success(Map.of(
                "message", "年度结算完成！",
                "yearNumber", report.getYearNumber(),
                "ratingScore", report.getRatingScore(),
                "titleAwarded", report.getTitleAwarded()
            ));
        } catch (Exception e) {
            return Result.fail("结算失败: " + e.getMessage());
        }
    }
}
