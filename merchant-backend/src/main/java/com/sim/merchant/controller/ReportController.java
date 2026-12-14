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

}
