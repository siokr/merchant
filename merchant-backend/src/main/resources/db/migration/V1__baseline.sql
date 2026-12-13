-- =====================================================================
-- V1: 基线结构（对应整改前的 20 张有效表）
-- 已剔除 3 张历史遗留表：
--   city_goods_price_backup_20260620 / player_chain_progress / event_chain
-- 生成方式：mysqldump --no-data --compact --skip-add-drop-table
-- 写法上使用 CREATE TABLE IF NOT EXISTS，便于对已存在的库建立基线
-- =====================================================================

SET NAMES utf8mb4;

-- mysqldump 按表名字母序导出，而表之间存在外键（如 city_goods_price -> goods），
-- 建表顺序无法满足依赖，因此迁移期间临时关闭外键检查，脚本末尾恢复。
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `achievement` (
  `id` int NOT NULL AUTO_INCREMENT,
  `achieve_key` varchar(50) NOT NULL,
  `name` varchar(50) NOT NULL,
  `description` varchar(200) DEFAULT NULL,
  `icon` varchar(10) DEFAULT NULL,
  `category` varchar(20) DEFAULT NULL,
  `target_value` int DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `achieve_key` (`achieve_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `annual_ranking` (
  `id` int NOT NULL AUTO_INCREMENT,
  `year_number` int NOT NULL,
  `user_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `rating_score` decimal(12,2) NOT NULL,
  `year_profit` decimal(15,2) NOT NULL,
  `final_assets` decimal(15,2) NOT NULL,
  `rank_position` int DEFAULT '0',
  `title_awarded` varchar(30) DEFAULT NULL,
  `report_id` int DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_year` (`user_id`,`year_number`),
  KEY `idx_year_rank` (`year_number`,`rank_position`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `annual_report` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `avatar` varchar(255) DEFAULT NULL,
  `year_number` int NOT NULL COMMENT '玩家生涯第几年',
  `year_days` int NOT NULL COMMENT '本年度消耗天数',
  `year_profit` decimal(15,2) NOT NULL COMMENT '年度净利润',
  `year_revenue` decimal(15,2) NOT NULL COMMENT '年度总收入',
  `year_cost` decimal(15,2) NOT NULL COMMENT '年度总成本',
  `bandit_count` int DEFAULT '0' COMMENT '遭遇山贼次数',
  `travel_count` int DEFAULT '0' COMMENT '旅行次数',
  `quest_count` int DEFAULT '0' COMMENT '完成任务数',
  `best_goods_id` int DEFAULT NULL,
  `best_goods_name` varchar(50) DEFAULT NULL COMMENT '最畅销商品名',
  `best_goods_qty` int DEFAULT '0',
  `best_goods_profit` decimal(15,2) DEFAULT '0.00',
  `final_assets` decimal(15,2) NOT NULL COMMENT '结算时总资产',
  `total_days` int NOT NULL COMMENT '结算时累计总天数',
  `rating_score` decimal(12,2) NOT NULL COMMENT 'PVP积分',
  `title_awarded` varchar(30) DEFAULT NULL COMMENT '年度称号',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_year` (`user_id`,`year_number`),
  KEY `idx_year_score` (`year_number`,`rating_score` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `city` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `description` text,
  `region` varchar(50) NOT NULL,
  `economic_tag` varchar(20) DEFAULT NULL COMMENT '经济标签',
  `specialty` varchar(100) DEFAULT NULL COMMENT '特产商品名',
  `description_long` text COMMENT '城市长篇介绍',
  `current_season` varchar(10) DEFAULT 'normal',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `city_event` (
  `id` int NOT NULL AUTO_INCREMENT,
  `city_id` int NOT NULL,
  `event_type` varchar(20) NOT NULL,
  `goods_id` int DEFAULT NULL,
  `effect_desc` varchar(200) DEFAULT NULL,
  `price_multiplier` decimal(3,2) DEFAULT '1.00',
  `start_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `end_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `city_id` (`city_id`),
  CONSTRAINT `city_event_ibfk_1` FOREIGN KEY (`city_id`) REFERENCES `city` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `city_goods_price` (
  `id` int NOT NULL AUTO_INCREMENT,
  `city_id` int NOT NULL,
  `goods_id` int NOT NULL,
  `buy_price` decimal(10,2) NOT NULL,
  `sell_price` decimal(10,2) NOT NULL,
  `supply` int DEFAULT '100',
  `last_updated` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `max_supply` int DEFAULT '100',
  PRIMARY KEY (`id`),
  KEY `city_id` (`city_id`),
  KEY `goods_id` (`goods_id`),
  CONSTRAINT `city_goods_price_ibfk_1` FOREIGN KEY (`city_id`) REFERENCES `city` (`id`),
  CONSTRAINT `city_goods_price_ibfk_2` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `city_reputation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `city_id` int NOT NULL,
  `reputation` int DEFAULT '0' COMMENT '澹版湜鍊?0-100',
  `level` varchar(20) DEFAULT 'stranger' COMMENT '澹版湜绛夌骇',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_city` (`user_id`,`city_id`),
  KEY `city_id` (`city_id`),
  CONSTRAINT `city_reputation_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`),
  CONSTRAINT `city_reputation_ibfk_2` FOREIGN KEY (`city_id`) REFERENCES `city` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `event_template` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `type` enum('positive','negative','neutral') NOT NULL,
  `description_tpl` varchar(500) NOT NULL,
  `effect_formula` text,
  `min_perception` int DEFAULT '0',
  `route_danger_min` int DEFAULT '0',
  `img_url_type` varchar(20) DEFAULT 'random',
  `has_choice` tinyint(1) DEFAULT '0',
  `choice_a_label` varchar(50) DEFAULT NULL,
  `choice_a_formula` text,
  `choice_b_label` varchar(50) DEFAULT NULL,
  `choice_b_formula` text,
  `description_tpl2` varchar(500) DEFAULT NULL,
  `description_tpl3` varchar(500) DEFAULT NULL,
  `required_goods_id` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `goods` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `category` varchar(50) NOT NULL,
  `base_price` decimal(10,2) NOT NULL,
  `weight` decimal(8,2) NOT NULL,
  `fragility` int DEFAULT '0',
  `legality` int DEFAULT '100',
  `perishable` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `m_user` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `signature` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '这个人很懒，什么都没有写' COMMENT '个性签名',
  `money` decimal(10,2) DEFAULT '1000.00' COMMENT '当前资金',
  `stamina` int DEFAULT '10' COMMENT '当前体力',
  `max_stamina` int DEFAULT '10' COMMENT '最大体力上限',
  `luck` int DEFAULT '5' COMMENT '运气值 (影响随机事件好坏)',
  `charm` int DEFAULT '5',
  `perception` int DEFAULT '5',
  `carrying_capacity` decimal(10,2) DEFAULT '100.00',
  `current_city_id` int DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `visited_cities` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `title` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT '行脚商人',
  `travel_count` int DEFAULT '0',
  `max_stamina_bonus` int DEFAULT '0',
  `total_days` int DEFAULT '0' COMMENT '总消耗天数',
  `year_number` int DEFAULT '1' COMMENT '当前年份',
  `year_start_days` int DEFAULT '0' COMMENT '本年度起始total_days快照',
  `year_profit` decimal(15,2) DEFAULT '0.00' COMMENT '本年度累计净利润',
  `year_revenue` decimal(15,2) DEFAULT '0.00' COMMENT '本年度总销售收入',
  `year_cost` decimal(15,2) DEFAULT '0.00' COMMENT '本年度总采购成本',
  `year_bandit_count` int DEFAULT '0' COMMENT '本年度遭遇山贼次数',
  `year_travel_count` int DEFAULT '0' COMMENT '本年度旅行次数',
  `year_quest_count` int DEFAULT '0' COMMENT '本年度完成任务数',
  `year_best_goods_id` int DEFAULT NULL COMMENT '本年度最畅销商品ID',
  `year_best_goods_qty` int DEFAULT '0' COMMENT '最畅销商品售出数量',
  `year_best_goods_profit` decimal(15,2) DEFAULT '0.00' COMMENT '最畅销商品利润',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS `player_achievement` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `achieve_id` int NOT NULL,
  `progress` int DEFAULT '0',
  `completed` tinyint DEFAULT '0',
  `completed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_achieve` (`user_id`,`achieve_id`),
  KEY `achieve_id` (`achieve_id`),
  CONSTRAINT `player_achievement_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`),
  CONSTRAINT `player_achievement_ibfk_2` FOREIGN KEY (`achieve_id`) REFERENCES `achievement` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `player_event_chain_progress` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `chain_key` varchar(50) NOT NULL,
  `current_stage` int NOT NULL DEFAULT '1',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_chain` (`user_id`,`chain_key`),
  CONSTRAINT `player_event_chain_progress_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `player_goods` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `goods_id` int NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  `bought_at_city_id` int DEFAULT NULL,
  `bought_price` decimal(10,2) NOT NULL,
  `bought_at_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  KEY `goods_id` (`goods_id`),
  KEY `bought_at_city_id` (`bought_at_city_id`),
  CONSTRAINT `player_goods_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`),
  CONSTRAINT `player_goods_ibfk_2` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`),
  CONSTRAINT `player_goods_ibfk_3` FOREIGN KEY (`bought_at_city_id`) REFERENCES `city` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `player_item` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `slot_index` tinyint NOT NULL,
  `item_type` varchar(50) NOT NULL,
  `item_name` varchar(100) NOT NULL,
  `effect_type` varchar(50) NOT NULL,
  `effect_value` decimal(8,2) NOT NULL,
  `quantity` int DEFAULT '1',
  `is_consumable` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_slot` (`user_id`,`slot_index`),
  CONSTRAINT `player_item_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`),
  CONSTRAINT `player_item_chk_1` CHECK ((`slot_index` between 1 and 10))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `player_partner` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `slot_index` tinyint NOT NULL,
  `partner_type` varchar(50) NOT NULL,
  `partner_name` varchar(100) NOT NULL,
  `effect_type` varchar(50) NOT NULL,
  `effect_value` decimal(8,2) NOT NULL,
  `acquire_desc` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_slot` (`user_id`,`slot_index`),
  CONSTRAINT `player_partner_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`),
  CONSTRAINT `player_partner_chk_1` CHECK ((`slot_index` between 1 and 3))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `player_quest` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `quest_type` varchar(20) NOT NULL,
  `goods_id` int DEFAULT NULL,
  `goods_name` varchar(50) DEFAULT NULL,
  `from_city_id` int DEFAULT NULL,
  `to_city_id` int DEFAULT NULL,
  `required_qty` int DEFAULT '1',
  `reward_per_unit` decimal(10,2) DEFAULT NULL,
  `bonus_reward` decimal(10,2) DEFAULT NULL,
  `status` varchar(10) DEFAULT 'active',
  `accepted_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `expires_at` datetime DEFAULT NULL,
  `completed_at` datetime DEFAULT NULL,
  `quest_template_id` int DEFAULT NULL,
  `progress` int DEFAULT '0',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `player_quest_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `m_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `quest_template` (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(100) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `quest_type` varchar(20) NOT NULL COMMENT 'deliver/buy/search',
  `goods_id` int DEFAULT NULL,
  `goods_name` varchar(100) DEFAULT NULL,
  `from_city_id` int NOT NULL COMMENT '接取城市',
  `to_city_id` int NOT NULL COMMENT '目标城市',
  `required_qty` int NOT NULL DEFAULT '1',
  `reward_money` decimal(10,2) NOT NULL DEFAULT '0.00',
  `reward_reputation` int DEFAULT '0',
  `time_limit_min` int NOT NULL DEFAULT '60' COMMENT '限时(分钟)',
  `difficulty` int DEFAULT '1' COMMENT '难度 1-3',
  `min_reputation` int DEFAULT '0' COMMENT '最低声望要求',
  PRIMARY KEY (`id`),
  KEY `from_city_id` (`from_city_id`),
  KEY `to_city_id` (`to_city_id`),
  CONSTRAINT `quest_template_ibfk_1` FOREIGN KEY (`from_city_id`) REFERENCES `city` (`id`),
  CONSTRAINT `quest_template_ibfk_2` FOREIGN KEY (`to_city_id`) REFERENCES `city` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `route` (
  `id` int NOT NULL AUTO_INCREMENT,
  `from_city_id` int NOT NULL,
  `to_city_id` int NOT NULL,
  `distance` int NOT NULL DEFAULT '100',
  `danger_level` int DEFAULT '0',
  `toll_fee` decimal(10,2) DEFAULT '0.00',
  PRIMARY KEY (`id`),
  KEY `from_city_id` (`from_city_id`),
  KEY `to_city_id` (`to_city_id`),
  CONSTRAINT `route_ibfk_1` FOREIGN KEY (`from_city_id`) REFERENCES `city` (`id`),
  CONSTRAINT `route_ibfk_2` FOREIGN KEY (`to_city_id`) REFERENCES `city` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `tavern_intel` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `city_id` int NOT NULL,
  `goods_id` int NOT NULL,
  `buy_price` decimal(10,2) DEFAULT NULL,
  `sell_price` decimal(10,2) DEFAULT NULL,
  `reliability` enum('exact','approximate') DEFAULT 'exact',
  `expires_at` timestamp NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `batch_id` varchar(255) DEFAULT NULL COMMENT '每次打探生成的唯一批次ID',
  `source_type` varchar(50) DEFAULT NULL COMMENT '打探来源: free / paid / deep',
  PRIMARY KEY (`id`),
  KEY `idx_user_expires` (`user_id`,`expires_at`),
  KEY `idx_user_city` (`user_id`,`city_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `travel_log` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL COMMENT '关联的用户ID',
  `from_city_id` int DEFAULT NULL,
  `to_city_id` int DEFAULT NULL,
  `route_id` int DEFAULT NULL,
  `event_id` int DEFAULT NULL,
  `event_desc` text COMMENT '发生的随机事件描述',
  `img_url` varchar(255) DEFAULT NULL COMMENT '配图URL',
  `profit` decimal(10,2) DEFAULT '0.00' COMMENT '本次交易盈亏',
  `balance_snapshot` decimal(10,2) DEFAULT '0.00' COMMENT '事件发生后的余额快照',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  `has_choice` tinyint(1) DEFAULT '0',
  `choice_a_label` varchar(50) DEFAULT NULL,
  `choice_b_label` varchar(50) DEFAULT NULL,
  `choice_a_formula` text,
  `choice_b_formula` text,
  `choice_pending` tinyint(1) DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`) USING BTREE COMMENT '加速查询某个用户的日志'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='旅行商人日志表';

SET FOREIGN_KEY_CHECKS = 1;
