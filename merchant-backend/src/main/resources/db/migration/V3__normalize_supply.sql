-- =====================================================================
-- V3: 存量数据规整
--
-- 背景：整改前的 SupplyRegenTask 与价格漂移任务会把 supply 抬高到
--       max_supply 之上（实测 17 行 supply > max_supply），
--       而稀缺度定价要求 0 <= supply <= max_supply。
-- 策略：不销毁已有的库存数值，而是把 max_supply 抬到与 supply 齐平
--       （语义 = 货架已满，稀缺度为 0），保证不变量成立且无数据损失。
-- 幂等：全部为条件 UPDATE，可安全重复执行。
-- =====================================================================

SET NAMES utf8mb4;

-- 1) 空值兜底：max_supply 缺失按 100 处理（与历史上 PriceService 的默认值一致）
UPDATE city_goods_price SET max_supply = 100 WHERE max_supply IS NULL;

-- 2) supply 缺失按 0 处理（PriceService 的现有语义）
UPDATE city_goods_price SET supply = 0 WHERE supply IS NULL;

-- 3) 修复 supply > max_supply 的不一致（抬高上限，不动库存）
UPDATE city_goods_price SET max_supply = supply WHERE supply > max_supply;

-- 4) 防御：负数库存归零
UPDATE city_goods_price SET supply = 0 WHERE supply < 0;
