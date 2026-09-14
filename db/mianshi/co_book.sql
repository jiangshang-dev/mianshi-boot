-- 码上 Offer 技术图书（分类 + 图书文件 + 阅读进度）
-- 可重复执行：建表 IF NOT EXISTS；菜单 NOT EXISTS
-- App 内按页阅读，不向用户展示文件类型

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 图书分类
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_book_category` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(64) NOT NULL COMMENT '分类名',
  `icon` varchar(32) DEFAULT NULL COMMENT 'emoji 或图标',
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_book_cat_sort` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技术图书分类';

INSERT INTO `co_book_category` (`id`, `create_time`, `name`, `icon`, `sort_no`, `status`, `remark`)
SELECT * FROM (
  SELECT 'book_cat_java' AS id, NOW() AS create_time, 'Java' AS name, '☕' AS icon, 10 AS sort_no, 1 AS status, '企业级开发首选' AS remark
  UNION ALL SELECT 'book_cat_db', NOW(), '数据库', '🗄️', 20, 1, '数据存储与管理'
  UNION ALL SELECT 'book_cat_ms', NOW(), '微服务', '⬡', 30, 1, '分布式架构实践'
  UNION ALL SELECT 'book_cat_ai', NOW(), 'AI / LLM', '🤖', 40, 1, '大模型与人工智能'
  UNION ALL SELECT 'book_cat_algo', NOW(), '算法', '🔗', 50, 1, '提升编程思维'
  UNION ALL SELECT 'book_cat_fe', NOW(), '前端', '<>', 60, 1, '构建精美的用户界面'
  UNION ALL SELECT 'book_cat_ops', NOW(), 'DevOps', '∞', 70, 1, '从开发到交付'
  UNION ALL SELECT 'book_cat_mobile', NOW(), '移动端', '📱', 80, 1, 'iOS / Android 开发'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_book_category` LIMIT 1);

-- ---------------------------------------------------------------------------
-- 2. 图书（封面 + 文件地址；App 阅读时不展示文件名）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_book` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `category_id` varchar(36) NOT NULL COMMENT '分类ID',
  `title` varchar(200) NOT NULL COMMENT '书名',
  `subtitle` varchar(255) DEFAULT NULL COMMENT '一句话简介',
  `author_name` varchar(64) DEFAULT NULL COMMENT '作者',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面',
  `pdf_url` varchar(512) NOT NULL COMMENT '图书文件（后台上传）',
  `quote_text` varchar(255) DEFAULT NULL COMMENT '金句',
  `tag` varchar(32) DEFAULT NULL COMMENT '角标，如重磅推荐',
  `page_count` int DEFAULT 0 COMMENT '总页数，可读时回写',
  `view_count` int DEFAULT 0,
  `like_count` int DEFAULT 0,
  `recommend` tinyint(1) DEFAULT 0 COMMENT '1本周精选/首页推荐',
  `featured` tinyint(1) DEFAULT 1 COMMENT '1精选图书',
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_book_cat` (`category_id`, `status`, `sort_no`),
  KEY `idx_co_book_rec` (`recommend`, `status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技术图书';

-- ---------------------------------------------------------------------------
-- 3. 阅读进度（登录用户）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_book_progress` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `book_id` varchar(36) NOT NULL,
  `page_index` int NOT NULL DEFAULT 0 COMMENT '当前页，从0开始',
  `page_count` int NOT NULL DEFAULT 0,
  `percent` int NOT NULL DEFAULT 0 COMMENT '0-100',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_book_progress` (`user_id`, `book_id`),
  KEY `idx_co_book_progress_user` (`user_id`, `update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图书阅读进度';

-- ---------------------------------------------------------------------------
-- 4. 管理端菜单：码上 Offer → 技术图书
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_book', 'co_menu_root', '技术图书', '/mianshi/book', 'layouts/default/index', 1, NULL, '/mianshi/bookList', 1, NULL, '1', 7.00, 0, 'ant-design:book-outlined', 0, 0, 0, 0, '分类与技术图书', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_book');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bcat', 'co_menu_book', '图书分类', '/mianshi/bookCategory', 'mianshi/bookCategory/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, 'Java/数据库等分类', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bcat');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_bbook', 'co_menu_book', '图书管理', '/mianshi/bookList', 'mianshi/bookList/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, '封面、分类、图书文件', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_bbook');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN ('co_menu_book', 'co_menu_bcat', 'co_menu_bbook')
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` rp
    WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
  );
