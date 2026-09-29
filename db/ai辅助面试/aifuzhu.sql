-- AI 辅助面试
-- 和模拟面试分开：听真人面试官，给候选人一段可以照着说的回答。
-- 不包含后台菜单。菜单请在「系统管理 → 菜单管理」手动新增：
--   菜单名称：AI辅助面试
--   访问路径：/mianshi/listenTurn
--   前端组件：mianshi/listenTurn/index
--   授权标识可空；接口已有 GET /mianshi/listenTurn/list

CREATE TABLE IF NOT EXISTS `co_listen_turn` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `session_id` varchar(36) NOT NULL COMMENT 'co_ai_chat_session.id，question_id=listen',
  `user_id` varchar(36) DEFAULT NULL,
  `turn_id` varchar(64) NOT NULL COMMENT '客户端幂等 ID',
  `seq` int DEFAULT 1,
  `question_text` varchar(2000) DEFAULT NULL COMMENT '面试官原话',
  `answer_text` mediumtext COMMENT '给候选人照着说的答法',
  `source` varchar(16) DEFAULT NULL COMMENT 'bank/llm',
  `question_id` varchar(64) DEFAULT NULL COMMENT '命中的 co_question.id',
  `match_score` double DEFAULT NULL,
  `latency_ms` int DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL COMMENT 'ok/rejected/quota/error',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_listen_turn_id` (`turn_id`),
  KEY `idx_co_listen_session` (`session_id`),
  KEY `idx_co_listen_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI辅助面试回合';

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_listen', 'listen_ai_enabled', '1', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'listen_ai_enabled');

INSERT INTO `co_ai_quota_rule`
(`id`, `create_by`, `create_time`, `scene`, `period_type`, `free_quota`, `member_quota`, `status`)
SELECT 'aqr_listen', 'admin', NOW(), 'listen_ai', 'day', 20, 100, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_ai_quota_rule` WHERE `scene` = 'listen_ai');

-- 会员原来不限次数。和模拟面试一样改成每天有上限，已单独改过正数的不覆盖。
UPDATE `co_ai_quota_rule`
SET `member_quota` = 100
WHERE `scene` = 'listen_ai' AND `member_quota` < 0;

-- 面试官原声。只存聆听阶段的 PCM 转成的 mp3，不含候选人自己的回答。
-- 请自行执行。服务不会在启动时改表。下面语句可以重复执行。
SET @listen_audio_url_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'co_listen_turn' AND COLUMN_NAME = 'audio_url'
);
SET @listen_audio_url_sql = IF(@listen_audio_url_exists = 0,
  'ALTER TABLE `co_listen_turn` ADD COLUMN `audio_url` varchar(512) DEFAULT NULL COMMENT ''面试官原声 mp3''',
  'SELECT 1');
PREPARE listen_audio_url_stmt FROM @listen_audio_url_sql;
EXECUTE listen_audio_url_stmt;
DEALLOCATE PREPARE listen_audio_url_stmt;

SET @listen_audio_ms_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'co_listen_turn' AND COLUMN_NAME = 'audio_ms'
);
SET @listen_audio_ms_sql = IF(@listen_audio_ms_exists = 0,
  'ALTER TABLE `co_listen_turn` ADD COLUMN `audio_ms` int DEFAULT NULL COMMENT ''原声时长毫秒''',
  'SELECT 1');
PREPARE listen_audio_ms_stmt FROM @listen_audio_ms_sql;
EXECUTE listen_audio_ms_stmt;
DEALLOCATE PREPARE listen_audio_ms_stmt;
