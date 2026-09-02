-- 广场主帖 + 广场回帖 合并为一个菜单「广场帖子」
-- 在已有库上手动执行；执行后重新登录或刷新菜单缓存。

UPDATE `sys_permission`
SET `name` = '广场帖子', `description` = '主帖与回帖审核', `update_time` = NOW()
WHERE `id` = 'co_menu_fpost';

UPDATE `sys_permission`
SET `hidden` = 1, `hide_tab` = 1, `description` = '已并入广场帖子', `update_time` = NOW()
WHERE `id` = 'co_menu_freply';
