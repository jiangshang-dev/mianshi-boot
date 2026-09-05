-- 商城现金单接入华为 IAP：订单记录验单凭证（已上线库执行一次即可）

SET NAMES utf8mb4;

ALTER TABLE `co_mall_order`
  ADD COLUMN `iap_product_id` varchar(128) DEFAULT NULL COMMENT 'AGC 应用内商品 ID' AFTER `pay_channel`,
  ADD COLUMN `iap_order_id` varchar(128) DEFAULT NULL COMMENT '华为 IAP 订单号' AFTER `iap_product_id`,
  ADD COLUMN `iap_purchase_token` varchar(256) DEFAULT NULL COMMENT '华为 IAP purchaseToken' AFTER `iap_order_id`;
