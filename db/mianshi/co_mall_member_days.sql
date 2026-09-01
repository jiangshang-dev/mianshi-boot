-- 商城虚拟商品可兑换会员天数
-- 可重复执行：列已存在会报错，忽略即可

SET NAMES utf8mb4;

ALTER TABLE `co_mall_product`
  ADD COLUMN `member_days` int NOT NULL DEFAULT 0 COMMENT '虚拟商品兑换会员天数，0表示非会员商品' AFTER `virtual_hint`;

UPDATE `co_mall_product`
SET `member_days` = 7
WHERE `name` LIKE '%七天会员%' AND IFNULL(`member_days`, 0) = 0;
