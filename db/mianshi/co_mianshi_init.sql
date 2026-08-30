/*
 码上 Offer（mianshi）业务库初始化脚本
 适用：JeecgBoot 3.9.x 单体 + MySQL 5.7+
 表前缀：co_（Code Offer）
 对应 App：鸿蒙「码上 Offer」
 Date: 2026-08-25
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. App 端用户（华为账号，与 sys_user 分离）
-- ============================================================
DROP TABLE IF EXISTS `co_app_user`;
CREATE TABLE `co_app_user` (
  `id` varchar(36) NOT NULL COMMENT '主键',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `open_id` varchar(128) NOT NULL COMMENT '华为 OpenID',
  `union_id` varchar(128) DEFAULT NULL COMMENT '华为 UnionID',
  `display_name` varchar(100) DEFAULT NULL COMMENT '昵称',
  `avatar_url` varchar(500) DEFAULT NULL COMMENT '头像 URL',
  `login_type` varchar(20) DEFAULT 'huawei' COMMENT '登录方式',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号（预留）',
  `status` tinyint(1) DEFAULT 1 COMMENT '状态 1正常 0禁用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(64) DEFAULT NULL COMMENT '最后登录 IP',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_open_id` (`open_id`),
  KEY `idx_union_id` (`union_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='App端用户';

-- ============================================================
-- 2. 题库分类（远程 API 分类，本地 MD 不入库）
-- ============================================================
DROP TABLE IF EXISTS `co_category`;
CREATE TABLE `co_category` (
  `id` varchar(64) NOT NULL COMMENT '分类ID，如 api.company.alibaba',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(100) NOT NULL COMMENT '分类名称',
  `icon` varchar(32) DEFAULT NULL COMMENT '图标 emoji',
  `parent_id` varchar(64) DEFAULT NULL COMMENT '父分类ID',
  `group_name` varchar(64) DEFAULT NULL COMMENT '分组：大厂真题/高频精选',
  `source` varchar(20) DEFAULT 'remote_api' COMMENT '数据源',
  `path` varchar(255) DEFAULT NULL COMMENT '路径（预留）',
  `order_num` int DEFAULT 0 COMMENT '排序',
  `article_count` int DEFAULT 0 COMMENT '题目/文章数',
  `status` tinyint(1) DEFAULT 1 COMMENT '1启用 0禁用',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_group_name` (`group_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库分类';

-- ============================================================
-- 3. 题目
-- ============================================================
DROP TABLE IF EXISTS `co_question`;
CREATE TABLE `co_question` (
  `id` varchar(64) NOT NULL COMMENT '题目ID，如 api-java-1',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `title` varchar(500) NOT NULL COMMENT '题目标题',
  `category_id` varchar(64) NOT NULL COMMENT '分类ID',
  `category_name` varchar(100) DEFAULT NULL COMMENT '分类名称（冗余）',
  `tags` varchar(500) DEFAULT NULL COMMENT '标签 JSON 数组',
  `difficulty` varchar(20) DEFAULT '中级' COMMENT '难度',
  `hot` tinyint(1) DEFAULT 0 COMMENT '是否热门',
  `content` mediumtext COMMENT '标准答案/正文',
  `interview_answer` mediumtext COMMENT '面试推荐回答',
  `knowledge_points` varchar(1000) DEFAULT NULL COMMENT '知识点 JSON 数组',
  `bilibili_urls` text DEFAULT NULL COMMENT 'B站视频链接 JSON 数组，可空',
  `view_count` int DEFAULT 0 COMMENT '浏览次数',
  `status` tinyint(1) DEFAULT 1 COMMENT '1发布 0下架',
  PRIMARY KEY (`id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_hot` (`hot`),
  FULLTEXT KEY `ft_title_content` (`title`, `content`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='面试题目';

-- ============================================================
-- 4. 用户收藏
-- ============================================================
DROP TABLE IF EXISTS `co_user_favorite`;
CREATE TABLE `co_user_favorite` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL COMMENT 'co_app_user.id',
  `question_id` varchar(64) NOT NULL COMMENT 'co_question.id',
  `question_title` varchar(500) DEFAULT NULL COMMENT '题目标题冗余',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_question` (`user_id`, `question_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户收藏';

-- ============================================================
-- 5. 用户题目掌握度
-- ============================================================
DROP TABLE IF EXISTS `co_user_question_progress`;
CREATE TABLE `co_user_question_progress` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `question_id` varchar(64) NOT NULL,
  `mastery` int DEFAULT 0 COMMENT '掌握度 0-100',
  `study_count` int DEFAULT 0 COMMENT '学习次数',
  `last_studied_time` datetime DEFAULT NULL COMMENT '最后学习时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_question` (`user_id`, `question_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户题目进度';

-- ============================================================
-- 6. 每日学习统计
-- ============================================================
DROP TABLE IF EXISTS `co_user_study_daily`;
CREATE TABLE `co_user_study_daily` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `study_date` date NOT NULL COMMENT '学习日期',
  `question_count` int DEFAULT 0 COMMENT '刷题数',
  `minutes` int DEFAULT 0 COMMENT '学习分钟',
  `mastered_count` int DEFAULT 0 COMMENT '新掌握数',
  `to_review_count` int DEFAULT 0 COMMENT '待复习数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `study_date`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日学习统计';

-- ============================================================
-- 7. 学习打卡
-- ============================================================
DROP TABLE IF EXISTS `co_user_checkin`;
CREATE TABLE `co_user_checkin` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `checkin_date` date NOT NULL COMMENT '打卡日期',
  `streak_count` int DEFAULT 1 COMMENT '连续打卡天数',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `checkin_date`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学习打卡';

-- ============================================================
-- 8. 薄弱知识点
-- ============================================================
DROP TABLE IF EXISTS `co_user_weak_topic`;
CREATE TABLE `co_user_weak_topic` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `topic_name` varchar(100) NOT NULL COMMENT '知识点名称',
  `question_id` varchar(64) DEFAULT NULL COMMENT '关联题目（可选）',
  `score` int DEFAULT 0 COMMENT '薄弱程度分 0-100',
  `source_type` varchar(20) DEFAULT 'study' COMMENT '来源 study/interview',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='薄弱知识点';

-- ============================================================
-- 9. 简历
-- ============================================================
DROP TABLE IF EXISTS `co_resume`;
CREATE TABLE `co_resume` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `file_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_url` varchar(500) DEFAULT NULL COMMENT 'OSS/MinIO 路径',
  `file_size` bigint DEFAULT 0 COMMENT '字节数',
  `mime_type` varchar(100) DEFAULT NULL COMMENT 'MIME 类型',
  `text_content` mediumtext COMMENT '解析后全文',
  `text_preview` varchar(2000) DEFAULT NULL COMMENT '预览摘要',
  `parse_status` varchar(20) DEFAULT 'pending' COMMENT 'pending/done/failed',
  `parse_error` varchar(500) DEFAULT NULL COMMENT '解析失败原因',
  `is_current` tinyint(1) DEFAULT 1 COMMENT '是否当前使用简历',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_current` (`user_id`, `is_current`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户简历';

-- ============================================================
-- 10. AI 题目助手会话
-- ============================================================
DROP TABLE IF EXISTS `co_ai_chat_session`;
CREATE TABLE `co_ai_chat_session` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) DEFAULT NULL,
  `question_id` varchar(64) NOT NULL COMMENT '关联题目',
  `question_title` varchar(500) DEFAULT NULL,
  `airag_app_id` varchar(36) DEFAULT NULL COMMENT '关联 airag_app（可选）',
  `ip_address` varchar(255) DEFAULT NULL COMMENT 'ip地址',
  `user_device` varchar(255) DEFAULT NULL COMMENT '用户设备',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_question_id` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI助手会话';

DROP TABLE IF EXISTS `co_ai_chat_message`;
CREATE TABLE `co_ai_chat_message` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `session_id` varchar(36) NOT NULL,
  `role` varchar(20) NOT NULL COMMENT 'user/assistant',
  `content` mediumtext NOT NULL,
  `token_usage` int DEFAULT 0 COMMENT 'Token 消耗（预留）',
  `ip_address` varchar(255) DEFAULT NULL COMMENT 'ip地址',
  `user_device` varchar(255) DEFAULT NULL COMMENT '用户设备',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI助手消息';

-- ============================================================
-- 11. 模拟面试
-- ============================================================
DROP TABLE IF EXISTS `co_interview_question`;
CREATE TABLE `co_interview_question` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `role` varchar(50) DEFAULT NULL COMMENT '适用岗位：Java后端/前端等',
  `level` varchar(50) DEFAULT NULL COMMENT '经验要求',
  `difficulty` varchar(20) DEFAULT NULL COMMENT '简单/中等/困难/大厂',
  `topic` varchar(100) DEFAULT NULL COMMENT '主题',
  `question` mediumtext NOT NULL COMMENT '主问题',
  `keywords` varchar(1000) DEFAULT NULL COMMENT '评分关键词 JSON',
  `follow_up` mediumtext COMMENT '追问题',
  `order_num` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_role_difficulty` (`role`, `difficulty`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试题库';

DROP TABLE IF EXISTS `co_interview_session`;
CREATE TABLE `co_interview_session` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` varchar(36) NOT NULL,
  `resume_id` varchar(36) DEFAULT NULL COMMENT '关联简历',
  `role` varchar(50) NOT NULL COMMENT '岗位',
  `level` varchar(50) NOT NULL COMMENT '经验',
  `difficulty` varchar(20) NOT NULL COMMENT '难度',
  `chat_mode` varchar(20) DEFAULT 'text' COMMENT 'text/voice',
  `status` varchar(20) DEFAULT 'ongoing' COMMENT 'ongoing/finished/cancelled',
  `started_at` datetime DEFAULT NULL,
  `ended_at` datetime DEFAULT NULL,
  `elapsed_seconds` int DEFAULT 0 COMMENT '耗时秒',
  `question_count` int DEFAULT 0 COMMENT '已答题数',
  `airag_app_id` varchar(36) DEFAULT NULL COMMENT 'AI Agent 应用ID',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试会话';

DROP TABLE IF EXISTS `co_interview_message`;
CREATE TABLE `co_interview_message` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `session_id` varchar(36) NOT NULL,
  `role` varchar(20) NOT NULL COMMENT 'interviewer/candidate/system',
  `content` mediumtext NOT NULL,
  `msg_type` varchar(20) DEFAULT 'answer' COMMENT 'opening/answer/followup/feedback/report',
  `score` int DEFAULT NULL COMMENT '单题得分（可选）',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试消息';

DROP TABLE IF EXISTS `co_interview_report`;
CREATE TABLE `co_interview_report` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `session_id` varchar(36) NOT NULL,
  `score` int DEFAULT 0 COMMENT '综合得分',
  `accuracy` int DEFAULT 0 COMMENT '正确性',
  `depth` int DEFAULT 0 COMMENT '深度',
  `expression` int DEFAULT 0 COMMENT '表达',
  `advantages` text COMMENT '优势 JSON 数组',
  `problems` text COMMENT '待提升 JSON 数组',
  `suggestions` text COMMENT '建议 JSON 数组',
  `summary` mediumtext COMMENT '总结评语',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试报告';

-- ============================================================
-- 种子数据：分类（技术方向 + 大厂真题 + 高频精选）
-- ============================================================
INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`) VALUES
('java', 'system', NOW(), 'Java', '☕', NULL, '技术方向', 'remote_api', 1, 73, 1),
('java.basis', 'system', NOW(), '基础', '📘', 'java', '技术方向', 'remote_api', 1, 14, 1),
('java.collection', 'system', NOW(), 'Java 集合', '📘', 'java', '技术方向', 'remote_api', 2, 12, 1),
('java.concurrent', 'system', NOW(), 'Java 并发', '📘', 'java', '技术方向', 'remote_api', 3, 16, 1),
('java.jvm', 'system', NOW(), 'JVM', '📘', 'java', '技术方向', 'remote_api', 4, 10, 1),
('database', 'system', NOW(), '数据库', '🗄️', NULL, '技术方向', 'remote_api', 2, 41, 1),
('database.mysql', 'system', NOW(), 'MySQL', '📘', 'database', '技术方向', 'remote_api', 1, 16, 1),
('database.redis', 'system', NOW(), 'Redis', '📘', 'database', '技术方向', 'remote_api', 2, 13, 1),
('cs-basics', 'system', NOW(), '计算机基础', '💻', NULL, '技术方向', 'remote_api', 3, 63, 1),
('system-design', 'system', NOW(), '系统设计', '🏗️', NULL, '技术方向', 'remote_api', 4, 31, 1),
('distributed', 'system', NOW(), '分布式', '🌐', NULL, '技术方向', 'remote_api', 5, 24, 1),
('high-performance', 'system', NOW(), '高性能', '⚡', NULL, '技术方向', 'remote_api', 6, 13, 1),
('high-availability', 'system', NOW(), '高可用', '🛡️', NULL, '技术方向', 'remote_api', 7, 8, 1),
('ai', 'system', NOW(), 'AI / LLM', '🤖', NULL, '技术方向', 'remote_api', 8, 33, 1),
('ai.agent', 'system', NOW(), 'Agent', '📘', 'ai', '技术方向', 'remote_api', 1, 12, 1),
('ai.rag', 'system', NOW(), 'RAG', '📘', 'ai', '技术方向', 'remote_api', 2, 10, 1),
('api.company', 'system', NOW(), '大厂真题', '🏢', NULL, '大厂真题', 'remote_api', 1, 0, 1),
('api.company.alibaba', 'system', NOW(), '阿里巴巴', '🟠', 'api.company', '大厂真题', 'remote_api', 1, 4, 1),
('api.company.bytedance', 'system', NOW(), '字节跳动', '⚫', 'api.company', '大厂真题', 'remote_api', 2, 4, 1),
('api.company.tencent', 'system', NOW(), '腾讯', '🔵', 'api.company', '大厂真题', 'remote_api', 3, 4, 1),
('api.company.meituan', 'system', NOW(), '美团', '🟡', 'api.company', '大厂真题', 'remote_api', 4, 4, 1),
('api.hot', 'system', NOW(), '高频精选', '🔥', NULL, '高频精选', 'remote_api', 2, 0, 1),
('api.hot.java100', 'system', NOW(), 'Java 高频 100 题', '☕', 'api.hot', '高频精选', 'remote_api', 1, 4, 1),
('api.hot.redis50', 'system', NOW(), 'Redis 高频 50 题', '📦', 'api.hot', '高频精选', 'remote_api', 2, 3, 1);

-- ============================================================
-- 种子数据：题目（对齐 App RemoteApiDataSource Mock）
-- ============================================================
INSERT INTO `co_question` (`id`, `create_by`, `create_time`, `title`, `category_id`, `category_name`, `tags`, `difficulty`, `hot`, `content`, `interview_answer`, `knowledge_points`, `status`) VALUES
('api-java-1', 'system', NOW(), 'HashMap 在 JDK 1.8 中的底层结构是什么？扩容机制了解吗？', 'api.hot.java100', 'Java 高频 100 题',
 '["集合","高频"]', '高频', 1,
 'JDK1.8 后：数组 + 链表 + 红黑树；树化阈值 8，退化 6；扩容 2 倍。',
 'HashMap 在 1.8 后是数组加链表或红黑树，顺着 put、hash、扩容讲。',
 '["HashMap","红黑树","扩容"]', 1),
('api-java-2', 'system', NOW(), 'JVM 内存结构有哪些？垃圾回收算法你熟悉哪些？', 'api.hot.java100', 'Java 高频 100 题',
 '["JVM"]', '高频', 1,
 '分代回收；Serial/Parallel/CMS/G1/ZGC；关注 STW 与吞吐/延迟权衡。',
 '先讲分代假设，再对比吞吐优先和低延迟收集器。',
 '["JVM","G1","CMS"]', 1),
('api-java-3', 'system', NOW(), 'Spring Boot 自动装配的原理是什么？', 'api.hot.java100', 'Java 高频 100 题',
 '["Spring Boot"]', '高频', 1,
 '@EnableAutoConfiguration + spring.factories / AutoConfiguration.imports 条件装配。',
 '核心是条件注解决定是否装配，结合 starter 例子说明。',
 '["Spring Boot","自动装配"]', 1),
('api-java-4', 'system', NOW(), 'MySQL 索引为什么用 B+ 树？什么情况下索引会失效？', 'api.hot.java100', 'Java 高频 100 题',
 '["MySQL","高频"]', '高频', 1,
 '违反最左前缀、对索引列运算、隐式转换、like 左模糊、优化器放弃索引等。',
 '先讲 B+Tree，再举失效 case，并用 Explain 验证。',
 '["MySQL","B+树","索引"]', 1),
('api-redis-1', 'system', NOW(), 'Redis 为什么这么快？', 'api.hot.redis50', 'Redis 高频 50 题',
 '["Redis","高频"]', '高频', 1,
 '我觉得 Redis 快主要有四点：内存、单线程、数据结构优化、协议简单。',
 '从内存、IO 多路复用、单线程无锁、高效数据结构展开。',
 '["Redis","性能"]', 1),
('api-redis-2', 'system', NOW(), '缓存穿透、击穿、雪崩怎么解决？', 'api.hot.redis50', 'Redis 高频 50 题',
 '["缓存","高频"]', '高频', 1,
 '穿透：空值/布隆；击穿：互斥锁/逻辑过期；雪崩：过期打散/多级缓存/限流。',
 '先区分三个概念，再分别讲方案和项目落地。',
 '["缓存穿透","缓存击穿","缓存雪崩"]', 1),
('api-redis-3', 'system', NOW(), 'Redisson 分布式锁与看门狗', 'api.hot.redis50', 'Redis 高频 50 题',
 '["分布式锁"]', '中级', 0,
 '看门狗在持锁线程存活时续期，避免业务未完成锁过期。',
 'SET NX PX + Lua 释放，以及 Redisson 看门狗续期。',
 '["Redisson","分布式锁"]', 1);

-- 大厂真题（阿里示例）
INSERT INTO `co_question` (`id`, `create_by`, `create_time`, `title`, `category_id`, `category_name`, `tags`, `difficulty`, `hot`, `content`, `interview_answer`, `knowledge_points`, `status`) VALUES
('api-alibaba-1', 'system', NOW(), '阿里常考：分布式事务如何解决？', 'api.company.alibaba', '阿里巴巴',
 '["分布式","事务"]', '困难', 1,
 '2PC/3PC、TCC、Saga、本地消息表、可靠消息最终一致性等。',
 '结合业务场景选型，说明一致性与可用性权衡。',
 '["分布式事务","TCC","Saga"]', 1),
('api-alibaba-2', 'system', NOW(), '阿里常考：高并发下如何保证接口幂等？', 'api.company.alibaba', '阿里巴巴',
 '["高并发","幂等"]', '困难', 1,
 'Token 机制、唯一索引、状态机、Redis SETNX 等。',
 '从接口设计、存储约束、分布式锁三个层面回答。',
 '["幂等","高并发"]', 1);

-- ============================================================
-- 种子数据：模拟面试题库（对齐 App InterviewEngine）
-- ============================================================
INSERT INTO `co_interview_question` (`id`, `create_by`, `create_time`, `role`, `level`, `difficulty`, `topic`, `question`, `keywords`, `follow_up`, `order_num`, `status`) VALUES
('iq-001', 'system', NOW(), 'Java 后端', '1～3 年', '中等', 'Java 集合',
 'HashMap 在 JDK 1.8 中的底层结构是什么？扩容机制了解吗？',
 '["数组","链表","红黑树","扩容","hash"]',
 '为什么链表长度到 8 会树化？退化阈值为什么是 6？', 1, 1),
('iq-002', 'system', NOW(), 'Java 后端', '1～3 年', '中等', 'JVM',
 'JVM 内存结构有哪些？垃圾回收算法你熟悉哪些？',
 '["堆","栈","方法区","G1","CMS","标记","回收"]',
 'G1 和 CMS 的区别是什么？什么场景选 G1？', 2, 1),
('iq-003', 'system', NOW(), 'Java 后端', '1～3 年', '中等', 'Spring',
 'Spring Boot 自动装配的原理是什么？',
 '["EnableAutoConfiguration","spring.factories","条件注解","starter"]',
 '如果让你自定义一个 Starter，你会怎么设计？', 3, 1),
('iq-004', 'system', NOW(), 'Java 后端', '1～3 年', '中等', 'Redis',
 'Redis 为什么这么快？缓存穿透、击穿、雪崩怎么解决？',
 '["内存","单线程","IO多路复用","布隆","互斥锁","过期"]',
 '如果用分布式锁解决缓存击穿，需要注意什么？', 4, 1),
('iq-005', 'system', NOW(), 'Java 后端', '1～3 年', '中等', 'MySQL',
 'MySQL 索引为什么用 B+ 树？什么情况下索引会失效？',
 '["B+树","最左前缀","Explain","回表","覆盖索引"]',
 '联合索引 (a,b,c)，where a=1 and c=3 能用到索引吗？', 5, 1),
('iq-006', 'system', NOW(), 'AI 应用开发', '1～3 年', '中等', 'AI / RAG',
 'RAG 的基本流程是什么？如何解决幻觉问题？',
 '["Embedding","向量","检索","重排","Prompt","知识库"]',
 '如果检索结果不相关，你会怎么优化？', 1, 1);

-- 技术方向示例题（避免 App 点进 Java/数据库/AI 时列表为空）
INSERT INTO `co_question` (`id`, `create_by`, `create_time`, `title`, `category_id`, `category_name`, `tags`, `difficulty`, `hot`, `content`, `interview_answer`, `knowledge_points`, `status`) VALUES
('java-basis-1', 'system', NOW(), '== 和 equals 的区别？', 'java.basis', '基础',
 '["Java","基础"]', '初级', 0,
 '== 比较引用（基本类型比数值）；equals 比较内容，需注意是否重写。',
 '先讲基本类型和引用类型，再举 String 常量池的例子。',
 '["equals","=="]', 1),
('java-collection-1', 'system', NOW(), 'HashMap 在 JDK 1.8 中的底层结构？', 'java.collection', 'Java 集合',
 '["集合","高频"]', '高频', 1,
 'JDK1.8 后：数组 + 链表 + 红黑树；树化阈值 8，退化 6；扩容 2 倍。',
 'HashMap 在 1.8 后是数组加链表或红黑树，顺着 put、hash、扩容讲。',
 '["HashMap","红黑树"]', 1),
('java-concurrent-1', 'system', NOW(), 'synchronized 和 ReentrantLock 区别？', 'java.concurrent', 'Java 并发',
 '["并发"]', '中级', 0,
 'synchronized JVM 内置；ReentrantLock 可中断、公平锁、Condition。',
 '从使用方式、底层实现、适用场景对比。',
 '["synchronized","ReentrantLock"]', 1),
('java-jvm-1', 'system', NOW(), 'JVM 内存结构有哪些？', 'java.jvm', 'JVM',
 '["JVM"]', '中级', 1,
 '堆、栈、方法区/元空间、程序计数器、本地方法栈。',
 '先讲运行时数据区，再讲 GC 发生在哪些区域。',
 '["JVM","运行时数据区"]', 1),
('mysql-1', 'system', NOW(), 'MySQL 索引为什么用 B+ 树？', 'database.mysql', 'MySQL',
 '["MySQL","索引"]', '中级', 1,
 'B+ 树适合磁盘 IO、范围查询、叶子节点链表。',
 '对比 B 树和 Hash，说明 InnoDB 选型原因。',
 '["B+树","索引"]', 1),
('redis-db-1', 'system', NOW(), '缓存穿透、击穿、雪崩怎么解决？', 'database.redis', 'Redis',
 '["Redis","缓存"]', '高频', 1,
 '穿透：空值/布隆；击穿：互斥锁/逻辑过期；雪崩：过期打散/多级缓存/限流。',
 '先区分三个概念，再分别讲方案和项目落地。',
 '["缓存穿透","缓存击穿","缓存雪崩"]', 1),
('ai-rag-1', 'system', NOW(), 'RAG 的基本流程是什么？', 'ai.rag', 'RAG',
 '["RAG","高频"]', '中级', 1,
 '文档切分 → Embedding → 向量检索 → 重排 → Prompt 注入 → LLM 生成。',
 '从知识库构建、检索增强到生成回答完整讲一遍。',
 '["RAG","Embedding"]', 1);

CREATE TABLE IF NOT EXISTS `co_interview_option` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `option_type` varchar(32) NOT NULL COMMENT 'role岗位/level经验/difficulty难度',
  `name` varchar(64) NOT NULL COMMENT '展示名称',
  `interviewer_title` varchar(64) DEFAULT NULL COMMENT '面试官人设，仅岗位使用',
  `aliases` varchar(255) DEFAULT NULL COMMENT '简历匹配关键词，逗号分隔',
  `focus_modules` varchar(512) DEFAULT NULL COMMENT '考察方向，逗号分隔',
  `is_default` tinyint(1) DEFAULT 0 COMMENT '是否默认选中',
  `order_num` int DEFAULT 0 COMMENT '排序，越小越靠前',
  `status` int DEFAULT 1 COMMENT '1启用 0停用',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_type_status_order` (`option_type`, `status`, `order_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试选项';

SET FOREIGN_KEY_CHECKS = 1;
