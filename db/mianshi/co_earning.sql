-- 双会员与内容付费 · 收益与结算
-- 收益流水、结算单、平台会员/广告分成、创作者钱包、提现、发布奖励规则
-- 金额统一为分；比例统一为基点 bp（10000 = 100%）
-- 余额只能由流水推导，禁止只改钱包不写流水

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 创作者收益流水（唯一索引保证订单/奖励/分成不重复入账）
-- source_type: ORDER/PUBLISH_REWARD/PLATFORM_SHARE/AD_SHARE/ADJUST
-- status: PENDING 待结算 / SETTLED 已结算 / CANCELLED 已撤销
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_earning_ledger` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL COMMENT '创作者',
  `space_id` varchar(32) DEFAULT NULL,
  `source_type` varchar(24) NOT NULL DEFAULT 'ORDER' COMMENT 'ORDER/PUBLISH_REWARD/PLATFORM_SHARE/AD_SHARE/ADJUST',
  `source_id` varchar(64) NOT NULL COMMENT '订单号或内容ID/分摊记录ID',
  `order_id` varchar(32) DEFAULT NULL COMMENT '订单来源，奖励类可为空',
  `biz_type` varchar(32) NOT NULL COMMENT 'SPACE_MEMBERSHIP/BLOG_PURCHASE/PUBLISH_REWARD/...',
  `gross_fen` int NOT NULL DEFAULT 0 COMMENT '订单金额',
  `fee_rate_bp` int NOT NULL DEFAULT 0,
  `platform_fee_fen` int NOT NULL DEFAULT 0,
  `net_fen` int NOT NULL DEFAULT 0,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SETTLED/CANCELLED',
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

-- ---------------------------------------------------------------------------
-- 2. 结算单
-- status: 0 待确认 / 1 可结算 / 2 已结算 / 3 已撤销
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_settlement_record` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `period_start` date DEFAULT NULL,
  `period_end` date DEFAULT NULL,
  `gross_fen` int NOT NULL DEFAULT 0,
  `fee_fen` int NOT NULL DEFAULT 0,
  `net_fen` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待确认 1可结算 2已结算 3已撤销',
  `settle_time` datetime DEFAULT NULL,
  `operator` varchar(50) DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_settle_user` (`user_id`, `status`, `period_end`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='结算单';

-- ---------------------------------------------------------------------------
-- 3. 平台会员访问与广告曝光统计（分成计算事实表）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_space_access_stat` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `stat_month` char(7) NOT NULL COMMENT 'yyyy-MM',
  `content_type` varchar(16) NOT NULL,
  `platform_vip_reads` int NOT NULL DEFAULT 0,
  `resource_gets` int NOT NULL DEFAULT 0,
  `ad_exposure` int NOT NULL DEFAULT 0,
  `ad_click` int NOT NULL DEFAULT 0,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_sas` (`space_id`, `stat_month`, `content_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台会员访问与广告曝光统计';

-- ---------------------------------------------------------------------------
-- 4. 分成规则（首期收入池比例/权重/结算日由运营在后台配置，代码不写死）
-- share_type: PLATFORM_VIP/AD；calc_basis: READ/RESOURCE/BOTH/AD
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_share_rule` (
  `id` varchar(32) NOT NULL,
  `share_type` varchar(16) NOT NULL COMMENT 'PLATFORM_VIP/AD',
  `stat_month` char(7) NOT NULL COMMENT 'yyyy-MM',
  `pool_fen` int NOT NULL DEFAULT 0 COMMENT '当月可分配池',
  `calc_basis` varchar(16) NOT NULL DEFAULT 'READ' COMMENT 'READ/RESOURCE/BOTH/AD',
  `settle_cycle` varchar(16) NOT NULL DEFAULT 'MONTHLY' COMMENT 'MONTHLY/QUARTERLY',
  `settle_day` int NOT NULL DEFAULT 10 COMMENT '结算日（次月第几天）',
  `read_weight_bp` int NOT NULL DEFAULT 0 COMMENT '阅读权重，基点',
  `resource_weight_bp` int NOT NULL DEFAULT 0 COMMENT '资源获取权重，基点',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0草稿 1确认并生成分摊 2已入账',
  `operator` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_share_rule` (`share_type`, `stat_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台会员/广告分成规则';

-- ---------------------------------------------------------------------------
-- 5. 月度分摊结果
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_share_record` (
  `id` varchar(32) NOT NULL,
  `share_type` varchar(16) NOT NULL COMMENT 'PLATFORM_VIP/AD',
  `stat_month` char(7) NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `read_count` int NOT NULL DEFAULT 0,
  `resource_count` int NOT NULL DEFAULT 0,
  `share_fen` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待确认 1已确认 2已入账 3已撤销',
  `settlement_id` varchar(32) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_share_record` (`share_type`, `stat_month`, `space_id`),
  KEY `idx_co_share_user` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分成分摊记录';

-- ---------------------------------------------------------------------------
-- 6. 创作者钱包（与积分账户独立）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_user_wallet` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `available_fen` int NOT NULL DEFAULT 0 COMMENT '可用余额',
  `pending_fen` int NOT NULL DEFAULT 0 COMMENT '待结算收益',
  `frozen_fen` int NOT NULL DEFAULT 0 COMMENT '提现审核中冻结',
  `total_income_fen` int NOT NULL DEFAULT 0 COMMENT '累计收益',
  `total_withdraw_fen` int NOT NULL DEFAULT 0 COMMENT '累计已提现',
  `version` int NOT NULL DEFAULT 0 COMMENT '乐观锁',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_wallet_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='创作者钱包';

-- ---------------------------------------------------------------------------
-- 7. 钱包流水（change_type: INCOME/SETTLE/WITHDRAW_APPLY/WITHDRAW_REJECT/WITHDRAW_PAID/REFUND_REVERSE/ADJUST）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_wallet_ledger` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `change_type` varchar(24) NOT NULL COMMENT 'INCOME/SETTLE/WITHDRAW_APPLY/WITHDRAW_REJECT/WITHDRAW_PAID/REFUND_REVERSE/ADJUST',
  `amount_fen` int NOT NULL COMMENT '正数入账，负数出账',
  `balance_fen` int NOT NULL COMMENT '变动后可用余额快照',
  `biz_type` varchar(32) DEFAULT NULL,
  `biz_id` varchar(64) DEFAULT NULL COMMENT '订单/结算单/提现单ID',
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_wallet_ledger_biz` (`change_type`, `biz_id`),
  KEY `idx_co_wallet_ledger_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='钱包流水';

-- ---------------------------------------------------------------------------
-- 8. 提现申请（首期仅支付宝，运营人工转账 + 后台填凭证）
-- status: 0 待审核 / 1 审核通过待打款 / 2 已打款 / 3 已驳回 / 4 已撤销
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_withdraw_apply` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `amount_fen` int NOT NULL,
  `fee_fen` int NOT NULL DEFAULT 0 COMMENT '提现手续费',
  `actual_fen` int NOT NULL COMMENT '实际到账',
  `account_type` varchar(16) NOT NULL DEFAULT 'ALIPAY',
  `account_name` varchar(64) NOT NULL COMMENT '收款人姓名',
  `account_no` varchar(128) NOT NULL COMMENT '支付宝账号（脱敏展示）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审核 1审核通过待打款 2已打款 3已驳回 4已撤销',
  `audit_by` varchar(50) DEFAULT NULL,
  `audit_time` datetime DEFAULT NULL,
  `audit_reason` varchar(255) DEFAULT NULL,
  `pay_voucher` varchar(512) DEFAULT NULL COMMENT '转账凭证',
  `pay_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_withdraw_user` (`user_id`, `status`, `create_time`),
  KEY `idx_co_withdraw_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='提现申请';

-- ---------------------------------------------------------------------------
-- 9. 创作者奖励规则（每月上限必填；奖励进待结算，不直接进可用余额）
-- trigger_type: PUBLISH_APPROVED/FEATURED/READ_MILESTONE
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_creator_reward_rule` (
  `id` varchar(32) NOT NULL,
  `rule_name` varchar(64) NOT NULL,
  `content_type` varchar(16) NOT NULL COMMENT 'BLOG/FORUM/VIDEO',
  `trigger_type` varchar(24) NOT NULL COMMENT 'PUBLISH_APPROVED/FEATURED/READ_MILESTONE',
  `threshold_value` int DEFAULT NULL COMMENT '阅读量门槛等',
  `reward_fen` int NOT NULL DEFAULT 0,
  `daily_limit_fen` int DEFAULT NULL COMMENT '单用户每日上限',
  `monthly_limit_fen` int DEFAULT NULL COMMENT '单用户每月上限',
  `status` tinyint NOT NULL DEFAULT 1,
  `start_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_reward_rule_type` (`content_type`, `trigger_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='创作者奖励规则';
