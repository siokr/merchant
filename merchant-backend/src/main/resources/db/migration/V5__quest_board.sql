-- =====================================================================
-- V5: 委托布告的数据修复
--
-- 背景：后端委托系统在 2026-06 就已实现，但前端一直没有入口，所以这些问题
--       从未被玩家路径暴露出来：
--   1) 16 条 quest_template 实际是 8 条内容各重复了两遍（id 1–8 与 9–16）
--   2) from_city_id = 3（长安）没有任何委托
--   3) 新手声望为 0，而多数委托 min_reputation 为 10–20 → 布告板永远是空的
--
-- 处理：
--   - 按「标题 + 出发城 + 目的城 + 商品 + 数量」去重，保留 id 最小的一条
--   - 给长安补两条委托
--   - 每座城市至少保留一条 min_reputation = 0 的入门委托，其余按难度分层
-- =====================================================================

SET NAMES utf8mb4;

-- 1) 去重
DELETE q FROM quest_template q
JOIN (
    SELECT title, from_city_id, to_city_id, goods_name, required_qty, MIN(id) AS keep_id
    FROM quest_template
    GROUP BY title, from_city_id, to_city_id, goods_name, required_qty
    HAVING COUNT(*) > 1
) d
  ON q.title = d.title
 AND q.from_city_id = d.from_city_id
 AND q.to_city_id = d.to_city_id
 AND q.goods_name = d.goods_name
 AND q.required_qty = d.required_qty
 AND q.id > d.keep_id;

-- 2) 长安（3）的委托：铁器 → 金陵、瓷器 → 敦煌
INSERT INTO quest_template
    (title, description, quest_type, goods_id, goods_name, from_city_id, to_city_id,
     required_qty, reward_money, reward_reputation, time_limit_min, difficulty, min_reputation)
SELECT '长安军需急递', '朝廷征调铁器运往金陵，数量不多但路程不近。', 'deliver',
       5, '铁器', 3, 2, 12, 260.00, 10, 120, 1, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM quest_template WHERE title = '长安军需急递' AND from_city_id = 3);

INSERT INTO quest_template
    (title, description, quest_type, goods_id, goods_name, from_city_id, to_city_id,
     required_qty, reward_money, reward_reputation, time_limit_min, difficulty, min_reputation)
SELECT '敦煌瓷运', '敦煌商号订了一批长安瓷器，须在瓷器行情走低前送到。', 'deliver',
       6, '瓷器', 3, 4, 10, 320.00, 15, 90, 2, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM quest_template WHERE title = '敦煌瓷运' AND from_city_id = 3);

-- 3) 声望门槛：每座城市的入门委托降到 0（洛阳、敦煌、楼兰各留一条起步单）
UPDATE quest_template SET min_reputation = 0 WHERE title = '长安军需' AND from_city_id = 1;
UPDATE quest_template SET min_reputation = 0 WHERE title = '香料大会补给' AND from_city_id = 4;
UPDATE quest_template SET min_reputation = 0 WHERE title = '金陵丝绸订单' AND from_city_id = 5;

-- 其余按难度收敛到可达区间（原值最高到 20，需要在该城反复交易很多次）
UPDATE quest_template SET min_reputation = 5  WHERE title = '楼兰药材短缺' AND from_city_id = 2;
UPDATE quest_template SET min_reputation = 10 WHERE title = '皇宫瓷器采购' AND from_city_id = 2;
UPDATE quest_template SET min_reputation = 10 WHERE title = '敦煌玉石急送' AND from_city_id = 5;
UPDATE quest_template SET min_reputation = 5  WHERE title = '敦煌瓷运' AND from_city_id = 3;
