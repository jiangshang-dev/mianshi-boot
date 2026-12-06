-- 创作者钱包/收益/提现（模块启动自动执行；完整脚本见 db/mianshi/co_earning.sql）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_user_wallet` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `available_fen` int NOT NULL DEFAULT 0,
  `pending_fen` int NOT NULL DEFAULT 0,
  `frozen_fen` int NOT NULL DEFAULT 0,
  `total_income_fen` int NOT NULL DEFAULT 0,
  `total_withdraw_fen` int NOT NULL DEFAULT 0,
  `version` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_wallet_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='创作者钱包';

CREATE TABLE IF NOT EXISTS `co_wallet_ledger` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `change_type` varchar(24) NOT NULL,
  `amount_fen` int NOT NULL,
  `balance_fen` int NOT NULL,
  `biz_type` varchar(32) DEFAULT NULL,
  `biz_id` varchar(64) DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_wallet_ledger_biz` (`change_type`, `biz_id`),
  KEY `idx_co_wallet_ledger_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='钱包流水';

CREATE TABLE IF NOT EXISTS `co_withdraw_apply` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `amount_fen` int NOT NULL,
  `fee_fen` int NOT NULL DEFAULT 0,
  `actual_fen` int NOT NULL,
  `account_type` varchar(16) NOT NULL DEFAULT 'ALIPAY',
  `account_name` varchar(64) NOT NULL,
  `account_no` varchar(128) NOT NULL,
  `status` tinyint NOT NULL DEFAULT 0,
  `audit_by` varchar(50) DEFAULT NULL,
  `audit_time` datetime DEFAULT NULL,
  `audit_reason` varchar(255) DEFAULT NULL,
  `pay_voucher` varchar(512) DEFAULT NULL,
  `pay_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_withdraw_user` (`user_id`, `status`, `create_time`),
  KEY `idx_co_withdraw_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='提现申请';

CREATE TABLE IF NOT EXISTS `co_earning_ledger` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `source_type` varchar(24) NOT NULL DEFAULT 'ORDER',
  `source_id` varchar(64) NOT NULL,
  `order_id` varchar(32) DEFAULT NULL,
  `biz_type` varchar(32) NOT NULL,
  `gross_fen` int NOT NULL DEFAULT 0,
  `fee_rate_bp` int NOT NULL DEFAULT 0,
  `platform_fee_fen` int NOT NULL DEFAULT 0,
  `net_fen` int NOT NULL DEFAULT 0,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `settle_id` varchar(32) DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_earning_source` (`source_type`, `source_id`, `user_id`),
  KEY `idx_co_earning_order` (`order_id`),
  KEY `idx_co_earning_user` (`user_id`, `status`, `create_time`),
  KEY `idx_co_earning_settle` (`settle_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='创作者收益流水';
