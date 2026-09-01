-- 积分签到 / 刷题时长 / 开通会员奖励
-- 可重复执行：列已存在会报错，忽略即可

SET NAMES utf8mb4;

ALTER TABLE `co_member_plan`
  ADD COLUMN `bonus_points` int NOT NULL DEFAULT 0 COMMENT '开通该套餐一次性奖励积分' AFTER `iap_type`;

UPDATE `co_member_plan` SET `bonus_points` = 100 WHERE `code` = 'month' AND `bonus_points` = 0;
UPDATE `co_member_plan` SET `bonus_points` = 350 WHERE `code` = 'quarter' AND `bonus_points` = 0;
UPDATE `co_member_plan` SET `bonus_points` = 1500 WHERE `code` = 'year' AND `bonus_points` = 0;
UPDATE `co_member_plan` SET `bonus_points` = 5000 WHERE `code` = 'lifetime' AND `bonus_points` = 0;

-- 签到规则（App 内置，后台改套餐奖励积分即可）
-- 连续第 1～7 天：10 / 15 / 20 / 30 / 40 / 50 / 80，断签从第 1 天重新计
-- 刷题：每满 10 分钟 +5 积分，每天最多 6 次（60 分钟 = 30 积分）
