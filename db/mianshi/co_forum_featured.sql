-- 广场主帖 / 回帖增加精华标记。已有库手动执行。

ALTER TABLE `co_forum_post`
  ADD COLUMN `featured` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1精华' AFTER `pinned`;

ALTER TABLE `co_forum_reply`
  ADD COLUMN `featured` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1精华' AFTER `like_count`;
