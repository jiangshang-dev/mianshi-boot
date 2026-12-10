-- 首页导航网站：分类与站点
-- 可重复执行；站点图标支持图片 URL，留空时前端用首字母兜底

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_nav_category` (
  `id` varchar(32) NOT NULL,
  `name` varchar(32) NOT NULL,
  `icon` varchar(255) DEFAULT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_nav_cat_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导航网站分类';

CREATE TABLE IF NOT EXISTS `co_nav_site` (
  `id` varchar(32) NOT NULL,
  `category_id` varchar(32) NOT NULL,
  `name` varchar(64) NOT NULL,
  `url` varchar(512) NOT NULL,
  `icon` varchar(512) DEFAULT NULL COMMENT '图标URL，可空',
  `description` varchar(255) DEFAULT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_nav_site_cat` (`category_id`, `status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导航站点';

INSERT INTO `co_nav_category` (`id`, `name`, `icon`, `sort_no`, `status`, `create_time`)
SELECT * FROM (
  SELECT 'co_nav_cat_tech' AS id, '技术社区' AS name, NULL AS icon, 1 AS sort_no, 1 AS status, NOW() AS create_time
  UNION ALL SELECT 'co_nav_cat_tool', '开发工具', NULL, 2, 1, NOW()
  UNION ALL SELECT 'co_nav_cat_study', '学习平台', NULL, 3, 1, NOW()
  UNION ALL SELECT 'co_nav_cat_job', '求职招聘', NULL, 4, 1, NOW()
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_nav_category` WHERE `id` = 'co_nav_cat_tech');

INSERT INTO `co_nav_site` (`id`, `category_id`, `name`, `url`, `icon`, `description`, `sort_no`, `status`, `create_time`)
SELECT * FROM (
  SELECT 'co_nav_site_github' AS id, 'co_nav_cat_tech' AS category_id, 'GitHub' AS name, 'https://github.com' AS url, 'https://favicon.im/github.com?larger=true' AS icon, '全球最大的代码托管平台' AS description, 1 AS sort_no, 1 AS status, NOW() AS create_time
  UNION ALL SELECT 'co_nav_site_juejin', 'co_nav_cat_tech', '掘金', 'https://juejin.cn', 'https://favicon.im/juejin.cn?larger=true', '开发者技术社区', 2, 1, NOW()
  UNION ALL SELECT 'co_nav_site_csdn', 'co_nav_cat_tech', 'CSDN', 'https://www.csdn.net', 'https://favicon.im/csdn.net?larger=true', '中文技术社区', 3, 1, NOW()
  UNION ALL SELECT 'co_nav_site_stackoverflow', 'co_nav_cat_tech', 'Stack Overflow', 'https://stackoverflow.com', 'https://favicon.im/stackoverflow.com?larger=true', '全球程序员问答社区', 4, 1, NOW()
  UNION ALL SELECT 'co_nav_site_v2ex', 'co_nav_cat_tech', 'V2EX', 'https://www.v2ex.com', 'https://favicon.im/v2ex.com?larger=true', '创意工作者的社区', 5, 1, NOW()
  UNION ALL SELECT 'co_nav_site_mdn', 'co_nav_cat_tool', 'MDN', 'https://developer.mozilla.org', 'https://favicon.im/developer.mozilla.org?larger=true', 'Web 开发权威文档', 1, 1, NOW()
  UNION ALL SELECT 'co_nav_site_caniuse', 'co_nav_cat_tool', 'Can I use', 'https://caniuse.com', 'https://favicon.im/caniuse.com?larger=true', '浏览器兼容性查询', 2, 1, NOW()
  UNION ALL SELECT 'co_nav_site_regex101', 'co_nav_cat_tool', 'Regex101', 'https://regex101.com', 'https://favicon.im/regex101.com?larger=true', '正则表达式在线调试', 3, 1, NOW()
  UNION ALL SELECT 'co_nav_site_json', 'co_nav_cat_tool', 'JSON 中文网', 'https://www.json.cn', 'https://favicon.im/json.cn?larger=true', 'JSON 格式化与校验', 4, 1, NOW()
  UNION ALL SELECT 'co_nav_site_postman', 'co_nav_cat_tool', 'Postman', 'https://www.postman.com', 'https://favicon.im/postman.com?larger=true', 'API 调试与协作', 5, 1, NOW()
  UNION ALL SELECT 'co_nav_site_leetcode', 'co_nav_cat_study', 'LeetCode', 'https://leetcode.cn', 'https://favicon.im/leetcode.cn?larger=true', '算法刷题与面试准备', 1, 1, NOW()
  UNION ALL SELECT 'co_nav_site_nowcoder', 'co_nav_cat_study', '牛客网', 'https://www.nowcoder.com', 'https://favicon.im/nowcoder.com?larger=true', '求职笔试面试题库', 2, 1, NOW()
  UNION ALL SELECT 'co_nav_site_bilibili', 'co_nav_cat_study', '哔哩哔哩', 'https://www.bilibili.com', 'https://favicon.im/bilibili.com?larger=true', '技术视频与学习区', 3, 1, NOW()
  UNION ALL SELECT 'co_nav_site_imooc', 'co_nav_cat_study', '慕课网', 'https://www.imooc.com', 'https://favicon.im/imooc.com?larger=true', 'IT 技能在线学习', 4, 1, NOW()
  UNION ALL SELECT 'co_nav_site_runoob', 'co_nav_cat_study', '菜鸟教程', 'https://www.runoob.com', 'https://favicon.im/runoob.com?larger=true', '编程入门教程', 5, 1, NOW()
  UNION ALL SELECT 'co_nav_site_boss', 'co_nav_cat_job', 'Boss 直聘', 'https://www.zhipin.com', 'https://favicon.im/zhipin.com?larger=true', '互联网求职招聘', 1, 1, NOW()
  UNION ALL SELECT 'co_nav_site_lagou', 'co_nav_cat_job', '拉勾网', 'https://www.lagou.com', 'https://favicon.im/lagou.com?larger=true', '互联网人才招聘', 2, 1, NOW()
  UNION ALL SELECT 'co_nav_site_shixiseng', 'co_nav_cat_job', '实习僧', 'https://www.shixiseng.com', 'https://favicon.im/shixiseng.com?larger=true', '大学生实习平台', 3, 1, NOW()
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_nav_site` WHERE `id` = 'co_nav_site_github');

-- 用户自定义导航：按 user_id 隔离，仅本人可见
CREATE TABLE IF NOT EXISTS `co_nav_user_site` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `name` varchar(64) NOT NULL,
  `url` varchar(512) NOT NULL,
  `icon` varchar(512) DEFAULT NULL COMMENT '图标URL，可空，空时前端用首字母兜底',
  `description` varchar(255) DEFAULT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_nav_user_site_user` (`user_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户自定义导航站点';
