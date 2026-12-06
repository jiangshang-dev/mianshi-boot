-- 双会员与内容付费 · 统一订单
-- 扩展 co_pay_order 承载平台会员/空间会员/内容/资源/合集订单
-- 已有库执行一次；列已存在会报错，忽略即可
-- 金额单位统一为分；比例统一为基点 bp（10000 = 100%）

SET NAMES utf8mb4;

-- 非平台会员订单不写套餐编码，放宽为可空
ALTER TABLE `co_pay_order`
  MODIFY COLUMN `plan_code` varchar(32) DEFAULT NULL COMMENT '平台会员套餐编码，其他业务为空',
  MODIFY COLUMN `channel` varchar(32) NOT NULL DEFAULT 'alipay' COMMENT 'alipay/wechat/huawei_iap/apple_pay',
  MODIFY COLUMN `status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/paid/refunded/closed/failed';

ALTER TABLE `co_pay_order`
  ADD COLUMN `biz_type` varchar(32) NOT NULL DEFAULT 'PLATFORM_MEMBERSHIP' COMMENT '业务类型' AFTER `order_no`,
  ADD COLUMN `biz_id` varchar(64) DEFAULT NULL COMMENT '业务对象ID' AFTER `biz_type`,
  ADD COLUMN `space_id` varchar(32) DEFAULT NULL COMMENT '空间会员/空间内容所属空间' AFTER `biz_id`,
  ADD COLUMN `subject` varchar(128) DEFAULT NULL COMMENT '订单标题' AFTER `space_id`,
  ADD COLUMN `seller_user_id` bigint DEFAULT NULL COMMENT '收款博主，平台会员为空' AFTER `user_id`,
  ADD COLUMN `original_amount_fen` int DEFAULT NULL COMMENT '原价' AFTER `amount_fen`,
  ADD COLUMN `deduct_fen` int NOT NULL DEFAULT 0 COMMENT '已购单篇抵扣金额（合集补差价）' AFTER `original_amount_fen`,
  ADD COLUMN `fee_rate_bp` int DEFAULT NULL COMMENT '抽成比例快照，10000=100%' AFTER `deduct_fen`,
  ADD COLUMN `pay_amount_fen` int DEFAULT NULL COMMENT '实付金额，回调校验用' AFTER `fee_rate_bp`,
  ADD COLUMN `snapshot_json` text COMMENT '商品/套餐/内容快照' AFTER `raw_payload`,
  ADD COLUMN `refund_time` datetime DEFAULT NULL AFTER `paid_time`,
  ADD COLUMN `refund_reason` varchar(255) DEFAULT NULL AFTER `refund_time`,
  ADD KEY `idx_co_pay_biz` (`biz_type`, `biz_id`),
  ADD KEY `idx_co_pay_space` (`space_id`, `status`);
