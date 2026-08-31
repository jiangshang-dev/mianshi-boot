-- 题目纠错：表 + 管理端菜单。可重复执行菜单段。
-- App 提交：POST /api/question-reports
-- 管理端建议：/mianshi/questionReport  →  mianshi/questionReport/index

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_question_report` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) DEFAULT NULL COMMENT 'co_app_user.id',
  `question_id` varchar(64) NOT NULL COMMENT 'co_question.id',
  `question_title` varchar(500) DEFAULT NULL COMMENT '提交时题目标题冗余',
  `report_type` varchar(32) NOT NULL COMMENT '答案有误/题干不清/内容过时/错别字/其他',
  `content` text NOT NULL COMMENT '用户说明',
  `contact` varchar(128) DEFAULT NULL,
  `status` tinyint(1) DEFAULT 0 COMMENT '0待处理 1已处理 2忽略',
  `remark` varchar(500) DEFAULT NULL COMMENT '运营备注',
  PRIMARY KEY (`id`),
  KEY `idx_co_qreport_question` (`question_id`),
  KEY `idx_co_qreport_status` (`status`),
  KEY `idx_co_qreport_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目纠错反馈';
