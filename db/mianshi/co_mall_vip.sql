-- 积分商城：会员积分免费、现金可免费或折扣。已有库手动执行。

ALTER TABLE `co_mall_product`
  ADD COLUMN `vip_points_free` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1会员积分兑换免费' AFTER `member_days`,
  ADD COLUMN `vip_cash_type` varchar(16) NOT NULL DEFAULT 'none' COMMENT 'none原价/free免费/discount折扣' AFTER `vip_points_free`,
  ADD COLUMN `vip_discount_pct` int NOT NULL DEFAULT 80 COMMENT '折后百分比，80=八折' AFTER `vip_cash_type`;
