-- =====================================================================
-- V4: 约束与索引补强
--
-- 1) annual_report 缺唯一键：ReportService.settleAnnualReport 在特定路径下
--    可能对同一 (user_id, year_number) 写入两行，之后 findByUserAndYear
--    会抛 TooManyResultsException（GET /api/report/my/{year} 永久 500）。
-- 2) travel_log 的常用查询是 WHERE user_id = ? ORDER BY create_time DESC，
--    仅有 idx_user_id 会触发 filesort。
-- 3) city_event 按 end_time > NOW() 过滤活跃事件，无索引会全表扫描。
--
-- 说明：MySQL 8 的 ADD KEY 不支持 IF NOT EXISTS，本文件依赖 Flyway
--       的执行记录保证只运行一次。
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE annual_report
    ADD UNIQUE KEY uk_user_year (user_id, year_number);

ALTER TABLE travel_log
    ADD KEY idx_user_create (user_id, create_time);

ALTER TABLE city_event
    ADD KEY idx_end_time (end_time);
