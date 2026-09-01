-- 收货地址菜单从只读改为可管理（已上线库执行一次即可）
UPDATE `sys_permission`
SET `description` = '用户收货地址'
WHERE `id` = 'co_menu_maddr';
