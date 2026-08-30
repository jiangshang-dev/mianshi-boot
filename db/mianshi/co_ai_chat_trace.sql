-- AI 问答 / 面试：会话和消息补 IP、设备字段
ALTER TABLE `co_ai_chat_message`
  ADD COLUMN `ip_address` varchar(255) DEFAULT NULL COMMENT 'ip地址' AFTER `token_usage`,
  ADD COLUMN `user_device` varchar(255) DEFAULT NULL COMMENT '用户设备' AFTER `ip_address`;

ALTER TABLE `co_ai_chat_session`
  ADD COLUMN `ip_address` varchar(255) DEFAULT NULL COMMENT 'ip地址' AFTER `airag_app_id`,
  ADD COLUMN `user_device` varchar(255) DEFAULT NULL COMMENT '用户设备' AFTER `ip_address`;
