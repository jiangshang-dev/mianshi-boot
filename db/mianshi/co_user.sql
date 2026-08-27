-- App 用户（华为账号登录），表前缀与题库一致用 co_
CREATE TABLE IF NOT EXISTS co_user (
  id bigint NOT NULL COMMENT '主键',
  username varchar(64) DEFAULT NULL,
  password varchar(128) DEFAULT NULL,
  salt varchar(32) DEFAULT NULL,
  nickname varchar(64) DEFAULT NULL,
  avatar varchar(512) DEFAULT NULL,
  phone varchar(32) DEFAULT NULL,
  email varchar(128) DEFAULT NULL,
  gender varchar(8) DEFAULT NULL,
  birthday datetime DEFAULT NULL,
  province varchar(64) DEFAULT NULL,
  city varchar(64) DEFAULT NULL,
  district varchar(64) DEFAULT NULL,
  sign varchar(255) DEFAULT NULL,
  cooking_level int DEFAULT NULL,
  taste_preference varchar(128) DEFAULT NULL,
  dietary_preference varchar(128) DEFAULT NULL,
  notify_enabled int DEFAULT 1,
  ai_enabled int DEFAULT 1 COMMENT 'AI开关 1开 0关',
  ai_violate_count int DEFAULT 0 COMMENT 'AI违规提问次数',
  activity_enabled int DEFAULT 1,
  growth_value int DEFAULT 0,
  points int DEFAULT 0,
  check_in_days int DEFAULT 0,
  member_status int DEFAULT 0,
  member_expire_time bigint DEFAULT NULL,
  member_plan_code varchar(64) DEFAULT NULL,
  register_source varchar(16) DEFAULT NULL COMMENT '注册端 harmony/ios/android',
  client_source varchar(16) DEFAULT NULL COMMENT '最近登录端 harmony/ios/android',
  status int DEFAULT 1,
  create_user int DEFAULT NULL,
  create_time bigint DEFAULT NULL,
  update_user int DEFAULT NULL,
  update_time bigint DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_co_user_username (username),
  KEY idx_co_user_phone (phone),
  KEY idx_co_user_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户';

CREATE TABLE IF NOT EXISTS co_user_auth (
  id bigint NOT NULL COMMENT '主键',
  user_id bigint NOT NULL,
  identity_type varchar(32) NOT NULL,
  identifier varchar(128) NOT NULL,
  credential varchar(512) DEFAULT NULL,
  nickname varchar(64) DEFAULT NULL,
  avatar varchar(512) DEFAULT NULL,
  create_user int DEFAULT NULL,
  create_time bigint DEFAULT NULL,
  update_user int DEFAULT NULL,
  update_time bigint DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_co_user_auth_type_id (identity_type, identifier),
  KEY idx_co_user_auth_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户第三方登录';

CREATE TABLE IF NOT EXISTS co_user_feedback (
  id bigint NOT NULL COMMENT '主键',
  user_id bigint DEFAULT NULL,
  feedback_type varchar(32) DEFAULT NULL,
  content text,
  contact varchar(128) DEFAULT NULL,
  images text,
  status int DEFAULT 0 COMMENT '0待处理 1已处理',
  create_time bigint DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_co_user_feedback_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户反馈';

ALTER TABLE co_user
    ADD COLUMN ai_enabled int DEFAULT 1 COMMENT 'AI开关 1开 0关',
  ADD COLUMN ai_violate_count int DEFAULT 0 COMMENT 'AI违规提问次数';