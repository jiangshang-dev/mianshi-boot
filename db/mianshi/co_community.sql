-- 码上 Offer：专栏（博客）+ 广场（论坛）
-- 可重复执行：建表 IF NOT EXISTS；菜单 / 开关 NOT EXISTS
-- 列已存在的 ALTER 报错可忽略
-- 不复用题库 co_category；用户 UGC 走阿里云审核，status=0 仅作者可见

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 0. 用户惩罚字段（与 AI / 题目评论同一套路，三次违规关开关）
-- ---------------------------------------------------------------------------
ALTER TABLE `co_user`
  ADD COLUMN `blog_comment_enabled` int DEFAULT 1 COMMENT '专栏评论开关 1开 0关' AFTER `comment_violate_count`,
  ADD COLUMN `blog_violate_count` int DEFAULT 0 COMMENT '专栏评论违规次数' AFTER `blog_comment_enabled`,
  ADD COLUMN `forum_post_enabled` int DEFAULT 1 COMMENT '广场发帖/回帖开关 1开 0关' AFTER `blog_violate_count`,
  ADD COLUMN `forum_violate_count` int DEFAULT 0 COMMENT '广场发帖/回帖违规次数' AFTER `forum_post_enabled`;

-- ---------------------------------------------------------------------------
-- 1. 专栏分类（App 顶部还有虚拟 Tab「推荐」，不入库，靠文章 recommend=1）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_blog_category` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(32) NOT NULL COMMENT '分类名，如 面试经验 / 后端',
  `icon` varchar(64) DEFAULT NULL,
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_blog_cat_sort` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏分类';

INSERT INTO `co_blog_category` (`id`, `create_time`, `name`, `icon`, `sort_no`, `status`)
SELECT * FROM (
  SELECT 'bcat_exp' AS id, NOW() AS create_time, '面试经验' AS name, '📝' AS icon, 10 AS sort_no, 1 AS status
  UNION ALL SELECT 'bcat_backend', NOW(), '后端', '☕', 20, 1
  UNION ALL SELECT 'bcat_frontend', NOW(), '前端', '🎨', 30, 1
  UNION ALL SELECT 'bcat_career', NOW(), '职场', '💼', 40, 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_blog_category` LIMIT 1);

-- ---------------------------------------------------------------------------
-- 2. 专栏文章（仅后台发布；content 存 Markdown）
-- vip_only=1 时 App 详情只返回摘要 + vip_preview（或按全局预览字数截断），正文需会员
-- recommend=1 出现在「推荐」Tab
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_blog_article` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `category_id` varchar(36) NOT NULL,
  `title` varchar(200) NOT NULL,
  `summary` varchar(500) DEFAULT NULL COMMENT '列表摘要',
  `cover_url` varchar(512) DEFAULT NULL,
  `content` mediumtext COMMENT 'Markdown 正文',
  `author_name` varchar(32) DEFAULT '码上 Offer',
  `vip_only` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1会员全文',
  `vip_preview` varchar(2000) DEFAULT NULL COMMENT '非会员可见的开头，空则按全局字数截断',
  `recommend` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1推荐Tab',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  `view_count` int NOT NULL DEFAULT 0,
  `like_count` int NOT NULL DEFAULT 0,
  `comment_count` int NOT NULL DEFAULT 0,
  `favorite_count` int NOT NULL DEFAULT 0,
  `sort_no` int DEFAULT 0,
  `publish_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_blog_art_cat` (`category_id`, `status`, `sort_no`),
  KEY `idx_co_blog_art_rec` (`recommend`, `status`, `publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏文章';

-- ---------------------------------------------------------------------------
-- 3. 专栏评论（树：parent_id / root_id；status=0 审核不通过仅自己可见）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_blog_comment` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `article_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_id` varchar(36) DEFAULT NULL,
  `root_id` varchar(36) DEFAULT NULL,
  `reply_to_user_id` bigint DEFAULT NULL,
  `reply_to_nickname` varchar(64) DEFAULT NULL,
  `content` varchar(2000) NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1公开 0审核不通过仅作者可见',
  `reject_reason` varchar(255) DEFAULT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `dislike_count` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_co_blog_cmt_art` (`article_id`, `status`, `create_time`),
  KEY `idx_co_blog_cmt_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏评论';

CREATE TABLE IF NOT EXISTS `co_blog_comment_vote` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `comment_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `vote` tinyint NOT NULL COMMENT '1赞 -1踩',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_blog_cmt_vote` (`comment_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏评论点赞踩';

CREATE TABLE IF NOT EXISTS `co_blog_like` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `article_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_blog_like` (`article_id`, `user_id`),
  KEY `idx_co_blog_like_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏文章点赞';

CREATE TABLE IF NOT EXISTS `co_blog_favorite` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `article_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(200) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_blog_fav` (`article_id`, `user_id`),
  KEY `idx_co_blog_fav_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏文章收藏';

-- 阅读发分幂等：同一用户同一文章只奖一次；每日上限另用 ledger biz_id 日期约束
CREATE TABLE IF NOT EXISTS `co_blog_read` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `article_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `rewarded` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1已发阅读积分',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_blog_read` (`article_id`, `user_id`),
  KEY `idx_co_blog_read_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='专栏阅读记录';

-- ---------------------------------------------------------------------------
-- 4. 广场分类 / 主帖 / 回帖
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_forum_category` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(32) NOT NULL,
  `icon` varchar(64) DEFAULT NULL,
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1,
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_forum_cat_sort` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场分类';

INSERT INTO `co_forum_category` (`id`, `create_time`, `name`, `icon`, `sort_no`, `status`)
SELECT * FROM (
  SELECT 'fcat_qa' AS id, NOW() AS create_time, '问答' AS name, '❓' AS icon, 10 AS sort_no, 1 AS status
  UNION ALL SELECT 'fcat_iv', NOW(), '面试', '🎯', 20, 1
  UNION ALL SELECT 'fcat_job', NOW(), '求职', '📌', 30, 1
  UNION ALL SELECT 'fcat_checkin', NOW(), '打卡', '✅', 40, 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_forum_category` LIMIT 1);

CREATE TABLE IF NOT EXISTS `co_forum_post` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `category_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(200) NOT NULL,
  `content` text NOT NULL COMMENT 'Markdown / 纯文本',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1公开 0审核不通过仅作者可见',
  `reject_reason` varchar(255) DEFAULT NULL,
  `pinned` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1置顶，后台设置',
  `featured` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1精华',
  `view_count` int NOT NULL DEFAULT 0,
  `like_count` int NOT NULL DEFAULT 0,
  `reply_count` int NOT NULL DEFAULT 0,
  `favorite_count` int NOT NULL DEFAULT 0,
  `last_reply_time` datetime DEFAULT NULL,
  `images` varchar(2048) DEFAULT NULL COMMENT '图片URL，逗号分隔',
  PRIMARY KEY (`id`),
  KEY `idx_co_forum_post_cat` (`category_id`, `status`, `pinned`, `last_reply_time`),
  KEY `idx_co_forum_post_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场主帖';

ALTER TABLE `co_forum_post`
  ADD COLUMN `images` varchar(2048) DEFAULT NULL COMMENT '图片URL，逗号分隔' AFTER `last_reply_time`;

-- 已有库如缺精华字段，再执行 db/mianshi/co_forum_featured.sql

CREATE TABLE IF NOT EXISTS `co_forum_reply` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `post_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_id` varchar(36) DEFAULT NULL COMMENT '空=直接回主帖',
  `reply_to_user_id` bigint DEFAULT NULL,
  `reply_to_nickname` varchar(64) DEFAULT NULL,
  `content` varchar(2000) NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1公开 0审核不通过仅作者可见',
  `reject_reason` varchar(255) DEFAULT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `featured` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1精华',
  PRIMARY KEY (`id`),
  KEY `idx_co_forum_reply_post` (`post_id`, `status`, `create_time`),
  KEY `idx_co_forum_reply_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场回帖';

CREATE TABLE IF NOT EXISTS `co_forum_like` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `target_type` varchar(16) NOT NULL COMMENT 'post / reply',
  `target_id` varchar(36) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_forum_like` (`user_id`, `target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场点赞';

CREATE TABLE IF NOT EXISTS `co_forum_favorite` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `post_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(200) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_forum_fav` (`post_id`, `user_id`),
  KEY `idx_co_forum_fav_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场主帖收藏';

-- 已有库如缺收藏表 / favorite_count，再执行 db/mianshi/co_forum_favorite.sql

-- ---------------------------------------------------------------------------
-- 5. 全局开关与规则（工作台开关 + 积分规则）
-- ---------------------------------------------------------------------------
INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_blog', 'blog_enabled', '1', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'blog_enabled');

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_forum', 'forum_enabled', '1', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'forum_enabled');

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_blog_pts', 'blog_read_points', '5', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'blog_read_points');

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_blog_cap', 'blog_read_daily_cap', '10', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'blog_read_daily_cap');

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_blog_vipn', 'blog_vip_preview_chars', '400', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'blog_vip_preview_chars');

INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`)
SELECT 'appset_forum_pts', 'forum_post_points', '3', NOW() FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_app_setting` WHERE `setting_key` = 'forum_post_points');

-- ---------------------------------------------------------------------------
-- 6. 管理端菜单
-- 专栏：分类 / 文章 / 评论 / 规则
-- 广场：分类 / 主帖 / 回帖 / 规则
-- 前端页面下一期实现：mianshi/blogXxx、mianshi/forumXxx
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_blog', 'co_menu_root', '专栏', '/mianshi/blog', 'layouts/default/index', 1, NULL, '/mianshi/blogArticle', 1, NULL, '1', 7.00, 0, 'ant-design:read-outlined', 0, 0, 0, 0, '后台发文，App 只读', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_blog');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bcat', 'co_menu_blog', '专栏分类', '/mianshi/blogCategory', 'mianshi/blogCategory/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, 'App 顶部 Tab', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bcat');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bart', 'co_menu_blog', '专栏文章', '/mianshi/blogArticle', 'mianshi/blogArticle/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, 'Markdown、推荐、VIP', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bart');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bcmt', 'co_menu_blog', '专栏评论', '/mianshi/blogComment', 'mianshi/blogComment/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, '审核与删除', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bcmt');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bset', 'co_menu_blog', '阅读规则', '/mianshi/blogSetting', 'mianshi/blogSetting/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '阅读积分、每日上限、VIP预览字数', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bset');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_forum', 'co_menu_root', '广场', '/mianshi/forum', 'layouts/default/index', 1, NULL, '/mianshi/forumPost', 1, NULL, '1', 8.00, 0, 'ant-design:comment-outlined', 0, 0, 0, 0, '用户发帖回帖', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_forum');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_fcat', 'co_menu_forum', '广场分类', '/mianshi/forumCategory', 'mianshi/forumCategory/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, 'App 顶部 Tab', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_fcat');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_fpost', 'co_menu_forum', '广场帖子', '/mianshi/forumPost', 'mianshi/forumPost/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, '主帖与回帖审核', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_fpost');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_freply', 'co_menu_forum', '广场回帖', '/mianshi/forumReply', 'mianshi/forumReply/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 1, 1, '已并入广场帖子', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_freply');

UPDATE `sys_permission`
SET `name` = '广场帖子', `description` = '主帖与回帖审核', `update_time` = NOW()
WHERE `id` = 'co_menu_fpost';

UPDATE `sys_permission`
SET `hidden` = 1, `hide_tab` = 1, `description` = '已并入广场帖子', `update_time` = NOW()
WHERE `id` = 'co_menu_freply';

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_fset', 'co_menu_forum', '发帖规则', '/mianshi/forumSetting', 'mianshi/forumSetting/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '发帖积分', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_fset');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN (
  'co_menu_blog', 'co_menu_bcat', 'co_menu_bart', 'co_menu_bcmt', 'co_menu_bset',
  'co_menu_forum', 'co_menu_fcat', 'co_menu_fpost', 'co_menu_freply', 'co_menu_fset'
)
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` rp
    WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
  );
