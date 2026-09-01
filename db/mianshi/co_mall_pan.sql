-- 网盘链接商品 + 订单快照（已上线库执行一次即可）
-- goods_type 增加 pan；pay_type 增加 both（积分或现金，下单时二选一）
-- 链接只在付款完成后写入订单，商品列表接口不会返回提取码

SET NAMES utf8mb4;

ALTER TABLE `co_mall_product`
  ADD COLUMN `pan_url` varchar(512) DEFAULT NULL COMMENT '网盘链接，付款后下发' AFTER `member_days`,
  ADD COLUMN `pan_code` varchar(64) DEFAULT NULL COMMENT '网盘提取码' AFTER `pan_url`;

ALTER TABLE `co_mall_order`
  ADD COLUMN `pan_url` varchar(512) DEFAULT NULL COMMENT '成交时快照的网盘链接' AFTER `admin_remark`,
  ADD COLUMN `pan_code` varchar(64) DEFAULT NULL COMMENT '成交时快照的提取码' AFTER `pan_url`;
