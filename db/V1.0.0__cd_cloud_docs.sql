-- ============================================================
-- AI智能云文档 MySQL 表结构
-- 数据库：与 JeecgBoot 同一库 jeecg-boot（或独立库 jeecg_cloud_docs）
-- 规范：JeecgEntity 字段 + del_flag；主键 ASSIGN_ID 字符串
-- 字符集：utf8mb4
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 空间（我的文档库 / 知识库）
-- ----------------------------
DROP TABLE IF EXISTS `cd_space`;
CREATE TABLE `cd_space` (
  `id` varchar(32) NOT NULL COMMENT '主键',
  `space_name` varchar(128) NOT NULL COMMENT '空间名称',
  `space_type` varchar(32) NOT NULL DEFAULT 'personal' COMMENT 'personal个人 / team团队 / wiki知识库',
  `owner_id` varchar(32) NOT NULL COMMENT '所有者用户ID（C端 fd_user.id）',
  `icon` varchar(255) DEFAULT NULL COMMENT '图标',
  `description` varchar(512) DEFAULT NULL COMMENT '简介',
  `sort_no` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 1 COMMENT '1正常 0停用',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` tinyint DEFAULT 0 COMMENT '0正常 1删除',
  `tenant_id` int DEFAULT NULL COMMENT '租户',
  PRIMARY KEY (`id`),
  KEY `idx_cd_space_owner` (`owner_id`, `del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-空间';

-- ----------------------------
-- 统一节点：文件夹 / 文档 / 多维表格 / 其它类型占位
-- ----------------------------
DROP TABLE IF EXISTS `cd_node`;
CREATE TABLE `cd_node` (
  `id` varchar(32) NOT NULL COMMENT '主键=节点ID',
  `space_id` varchar(32) NOT NULL COMMENT '所属空间',
  `parent_id` varchar(32) NOT NULL DEFAULT '0' COMMENT '父节点，根为0',
  `node_type` varchar(32) NOT NULL COMMENT 'folder/doc/sheet/slides/bitable/form/mindnote/whiteboard/mindmap/flowchart',
  `title` varchar(255) NOT NULL DEFAULT '未命名文档' COMMENT '标题',
  `icon` varchar(255) DEFAULT NULL COMMENT '自定义图标',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面',
  `owner_id` varchar(32) NOT NULL COMMENT '所有者',
  `owner_name` varchar(64) DEFAULT NULL COMMENT '所有者昵称冗余，列表免联表',
  `owner_avatar` varchar(512) DEFAULT NULL COMMENT '所有者头像冗余',
  `bitable_id` varchar(32) DEFAULT NULL COMMENT 'node_type=bitable 时关联 cd_bitable.id',
  `file_url` varchar(512) DEFAULT NULL COMMENT '源文件OSS地址（导入原始件）',
  `file_ext` varchar(16) DEFAULT NULL COMMENT '原始扩展名',
  `revision` bigint DEFAULT 0 COMMENT '内容版本，乐观锁',
  `word_count` int DEFAULT 0 COMMENT '字数',
  `is_star` tinyint DEFAULT 0 COMMENT '拥有者是否星标',
  `is_external` tinyint DEFAULT 0 COMMENT '外部共享标记（列表「外部」徽标）',
  `sort_no` int DEFAULT 0 COMMENT '同级排序',
  `status` tinyint DEFAULT 1 COMMENT '1正常 2回收站 0彻底不可见',
  `delete_time` datetime DEFAULT NULL COMMENT '进入回收站时间',
  `delete_by` varchar(32) DEFAULT NULL COMMENT '删除人',
  `last_open_time` datetime DEFAULT NULL COMMENT '最近打开',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `del_flag` tinyint DEFAULT 0,
  `tenant_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cd_node_space_parent` (`space_id`, `parent_id`, `del_flag`, `status`),
  KEY `idx_cd_node_owner` (`owner_id`, `del_flag`, `status`),
  KEY `idx_cd_node_type` (`node_type`),
  KEY `idx_cd_node_update` (`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-节点（文件树）';

-- ----------------------------
-- 节点权限（拥有者默认 owner，分享写入 viewer/editor）
-- ----------------------------
DROP TABLE IF EXISTS `cd_node_perm`;
CREATE TABLE `cd_node_perm` (
  `id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL COMMENT '节点',
  `principal_type` varchar(16) NOT NULL DEFAULT 'user' COMMENT 'user用户 / dept部门',
  `principal_id` varchar(32) NOT NULL COMMENT '主体ID',
  `perm_role` varchar(16) NOT NULL COMMENT 'owner/manage/edit/view/share',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_perm` (`node_id`, `principal_type`, `principal_id`),
  KEY `idx_cd_perm_user` (`principal_id`, `perm_role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-节点权限';

-- ----------------------------
-- 分享链接
-- ----------------------------
DROP TABLE IF EXISTS `cd_share`;
CREATE TABLE `cd_share` (
  `id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL,
  `share_token` varchar(64) NOT NULL COMMENT '链接token',
  `share_perm` varchar(16) NOT NULL DEFAULT 'view' COMMENT 'view/edit',
  `need_login` tinyint DEFAULT 1 COMMENT '是否需登录',
  `password` varchar(64) DEFAULT NULL COMMENT '提取码（可空）',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间空=永久',
  `enable_flag` tinyint DEFAULT 1,
  `view_count` int DEFAULT 0,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_share_token` (`share_token`),
  KEY `idx_cd_share_node` (`node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-分享';

-- ----------------------------
-- 收藏（飞书「收藏」列表）
-- ----------------------------
DROP TABLE IF EXISTS `cd_favorite`;
CREATE TABLE `cd_favorite` (
  `id` varchar(32) NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL,
  `sort_no` int DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_fav` (`user_id`, `node_id`),
  KEY `idx_cd_fav_user` (`user_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-收藏';

-- ----------------------------
-- 最近访问
-- ----------------------------
DROP TABLE IF EXISTS `cd_recent`;
CREATE TABLE `cd_recent` (
  `id` varchar(32) NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL,
  `open_time` datetime NOT NULL COMMENT '最近打开时间',
  `open_count` int DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_recent` (`user_id`, `node_id`),
  KEY `idx_cd_recent_user_time` (`user_id`, `open_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-最近访问';

-- ----------------------------
-- 文档版本元数据（正文在 Mongo cd_doc_snapshot）
-- ----------------------------
DROP TABLE IF EXISTS `cd_doc_version`;
CREATE TABLE `cd_doc_version` (
  `id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL,
  `revision` bigint NOT NULL,
  `version_name` varchar(64) DEFAULT NULL COMMENT '版本名，可空',
  `summary` varchar(512) DEFAULT NULL COMMENT '变更摘要',
  `mongo_snapshot_id` varchar(64) DEFAULT NULL COMMENT 'Mongo快照_id',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_ver` (`node_id`, `revision`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-版本元数据';

-- ----------------------------
-- 评论
-- ----------------------------
DROP TABLE IF EXISTS `cd_comment`;
CREATE TABLE `cd_comment` (
  `id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL,
  `parent_id` varchar(32) DEFAULT '0' COMMENT '回复父评论',
  `block_id` varchar(64) DEFAULT NULL COMMENT '锚定的编辑器块ID',
  `content` varchar(2000) NOT NULL COMMENT '评论内容',
  `user_id` varchar(32) NOT NULL,
  `user_name` varchar(64) DEFAULT NULL,
  `status` tinyint DEFAULT 1 COMMENT '1正常 0隐藏',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_cd_cmt_node` (`node_id`, `del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-评论';

-- ----------------------------
-- 导入导出任务
-- ----------------------------
DROP TABLE IF EXISTS `cd_convert_task`;
CREATE TABLE `cd_convert_task` (
  `id` varchar(32) NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `parent_id` varchar(32) DEFAULT '0' COMMENT '导入落到的父文件夹',
  `task_type` varchar(16) NOT NULL COMMENT 'import / export',
  `source_format` varchar(16) DEFAULT NULL COMMENT 'pdf/docx/pptx/xlsx/md',
  `target_format` varchar(16) DEFAULT NULL COMMENT 'doc/pdf/docx/pptx/xlsx',
  `node_id` varchar(32) DEFAULT NULL COMMENT '导出源 或 导入结果节点',
  `file_name` varchar(255) DEFAULT NULL,
  `file_url` varchar(512) DEFAULT NULL COMMENT '源文件或产物OSS',
  `result_url` varchar(512) DEFAULT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/running/success/fail',
  `progress` int DEFAULT 0 COMMENT '0-100',
  `error_msg` varchar(1000) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_cd_cvt_user` (`user_id`, `create_time`),
  KEY `idx_cd_cvt_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-导入导出任务';

-- ----------------------------
-- 模板（一期仅空白文档 / 空白多维表格）
-- ----------------------------
DROP TABLE IF EXISTS `cd_template`;
CREATE TABLE `cd_template` (
  `id` varchar(32) NOT NULL,
  `tpl_code` varchar(64) NOT NULL COMMENT 'blank_doc / blank_bitable',
  `tpl_name` varchar(128) NOT NULL,
  `node_type` varchar(32) NOT NULL,
  `category` varchar(64) DEFAULT 'recommended' COMMENT 'recommended 等，对应飞书模板侧栏',
  `cover_url` varchar(512) DEFAULT NULL,
  `description` varchar(512) DEFAULT NULL,
  `payload_json` text COMMENT '预置内容，空白为 {}',
  `sort_no` int DEFAULT 0,
  `status` tinyint DEFAULT 1,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_tpl_code` (`tpl_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-模板';

INSERT INTO `cd_template` (`id`, `tpl_code`, `tpl_name`, `node_type`, `category`, `description`, `payload_json`, `sort_no`, `status`, `create_by`, `create_time`, `del_flag`)
VALUES
('3000000000000000001', 'blank_doc', '新建空白文档', 'doc', 'recommended', '空白云文档', '{}', 1, 1, 'admin', NOW(), 0),
('3000000000000000002', 'blank_bitable', '新建空白多维表格', 'bitable', 'recommended', '空白多维表格', '{}', 2, 1, 'admin', NOW(), 0);

-- ----------------------------
-- 多维表格应用
-- ----------------------------
DROP TABLE IF EXISTS `cd_bitable`;
CREATE TABLE `cd_bitable` (
  `id` varchar(32) NOT NULL,
  `node_id` varchar(32) NOT NULL COMMENT '对应 cd_node',
  `app_name` varchar(128) DEFAULT '未命名多维表格',
  `icon` varchar(255) DEFAULT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_bt_node` (`node_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多维表格-应用';

-- ----------------------------
-- 数据表
-- ----------------------------
DROP TABLE IF EXISTS `cd_bitable_table`;
CREATE TABLE `cd_bitable_table` (
  `id` varchar(32) NOT NULL,
  `app_id` varchar(32) NOT NULL COMMENT 'cd_bitable.id',
  `table_name` varchar(128) NOT NULL DEFAULT '数据表',
  `description` varchar(512) DEFAULT NULL,
  `sort_no` int DEFAULT 0,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_cd_btt_app` (`app_id`, `del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多维表格-数据表';

-- ----------------------------
-- 字段（飞书字段类型）
-- ----------------------------
DROP TABLE IF EXISTS `cd_bitable_field`;
CREATE TABLE `cd_bitable_field` (
  `id` varchar(32) NOT NULL,
  `table_id` varchar(32) NOT NULL,
  `field_name` varchar(128) NOT NULL COMMENT '列名',
  `field_key` varchar(64) NOT NULL COMMENT '写入 Mongo fields 的 key',
  `field_type` varchar(32) NOT NULL COMMENT 'text/number/select/multiSelect/date/checkbox/user/url/attachment/formula/phone/email',
  `is_primary` tinyint DEFAULT 0 COMMENT '是否主键列（飞书首列锁定）',
  `is_hidden` tinyint DEFAULT 0,
  `options_json` varchar(2000) DEFAULT NULL COMMENT '单选/多选选项 JSON',
  `format_json` varchar(500) DEFAULT NULL COMMENT '数字精度、日期格式等',
  `sort_no` int DEFAULT 0,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cd_field_key` (`table_id`, `field_key`),
  KEY `idx_cd_field_table` (`table_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多维表格-字段';

-- ----------------------------
-- 视图：表格 / 看板 / 画册（一期先做表格）
-- ----------------------------
DROP TABLE IF EXISTS `cd_bitable_view`;
CREATE TABLE `cd_bitable_view` (
  `id` varchar(32) NOT NULL,
  `table_id` varchar(32) NOT NULL,
  `view_name` varchar(128) NOT NULL DEFAULT '表格',
  `view_type` varchar(32) NOT NULL DEFAULT 'grid' COMMENT 'grid表格 kanban看板 gallery画册',
  `filter_json` text COMMENT '筛选',
  `sort_json` text COMMENT '排序',
  `group_json` text COMMENT '分组',
  `field_show_json` text COMMENT '列显示与宽度',
  `row_height` varchar(16) DEFAULT 'short' COMMENT 'short/medium/tall/extraTall',
  `is_default` tinyint DEFAULT 0,
  `sort_no` int DEFAULT 0,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` tinyint DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_cd_view_table` (`table_id`, `del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多维表格-视图';

-- ----------------------------
-- AI 文档侧会话索引（正文仍在 Redis AgentState；便于后台统计）
-- ----------------------------
DROP TABLE IF EXISTS `cd_ai_session`;
CREATE TABLE `cd_ai_session` (
  `id` varchar(32) NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `node_id` varchar(32) DEFAULT NULL COMMENT '关联文档，可空',
  `scene` varchar(32) NOT NULL COMMENT 'chat对话 polish润色 write帮写 bitable_build',
  `title` varchar(128) DEFAULT '新对话',
  `status` tinyint DEFAULT 1 COMMENT '1进行中 0结束',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cd_ai_user` (`user_id`, `scene`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档-AI会话索引';

SET FOREIGN_KEY_CHECKS = 1;
