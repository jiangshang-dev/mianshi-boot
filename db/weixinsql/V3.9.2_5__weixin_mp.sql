-- 公众号草稿：按租户保存配置与文章，并挂到后台菜单

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS wx_mp_config (
    id          VARCHAR(32)  NOT NULL,
    tenant_id   INT          NULL,
    app_id      VARCHAR(64)  NULL,
    app_secret  VARCHAR(128) NULL,
    create_by   VARCHAR(50)  NULL,
    create_time DATETIME     NULL,
    update_by   VARCHAR(50)  NULL,
    update_time DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_wx_mp_tenant (tenant_id)
) COMMENT '租户公众号 AppID/AppSecret，空字段回落配置文件';

CREATE TABLE IF NOT EXISTS wx_article (
    id              VARCHAR(32)   NOT NULL,
    tenant_id       INT           NULL,
    title           VARCHAR(64)   NOT NULL,
    author          VARCHAR(16)   NULL,
    digest          VARCHAR(120)  NULL,
    content         MEDIUMTEXT    NOT NULL,
    content_md      MEDIUMTEXT    NULL,
    thumb_media_id  VARCHAR(128)  NULL,
    draft_media_id  VARCHAR(128)  NULL,
    status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0 未同步 1 已进草稿箱 2 失败',
    sync_message    VARCHAR(512)  NULL,
    create_by       VARCHAR(50)   NULL,
    create_time     DATETIME      NULL,
    update_by       VARCHAR(50)   NULL,
    update_time     DATETIME      NULL,
    PRIMARY KEY (id),
    KEY idx_wx_article_tenant (tenant_id)
) COMMENT '写入公众号草稿箱的文章';

CREATE TABLE IF NOT EXISTS wx_template (
    id          VARCHAR(32)  NOT NULL,
    tenant_id   INT          NULL,
    industry    VARCHAR(32)  NULL,
    name        VARCHAR(64)  NOT NULL,
    title       VARCHAR(64)  NULL,
    digest      VARCHAR(120) NULL,
    content_md  MEDIUMTEXT   NULL,
    sort_num    INT          NOT NULL DEFAULT 0,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
    create_by   VARCHAR(50)  NULL,
    create_time DATETIME     NULL,
    update_by   VARCHAR(50)  NULL,
    update_time DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_wx_template_tenant (tenant_id)
) COMMENT '运营维护的公众号文章模板';

DELETE FROM sys_role_permission WHERE permission_id LIKE 'wx_menu_%';
DELETE FROM sys_permission WHERE id LIKE 'wx_menu_%';

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('wx_menu_root', '', '公众号', '/weixin', 'layouts/default/index', 1, NULL, '/weixin/editor', 0, NULL, '1', 3.00, 0, 'ant-design:wechat-outlined', 0, 0, 0, 0, '公众号草稿 SaaS', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('wx_menu_editor', 'wx_menu_root', '写草稿', '/weixin/editor', 'weixin/editor/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('wx_menu_template', 'wx_menu_root', '模板库', '/weixin/template', 'weixin/template/index', 1, NULL, NULL, 1, NULL, '1', 1.50, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('wx_menu_articles', 'wx_menu_root', '发送记录', '/weixin/articles', 'weixin/articles/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('wx_menu_config', 'wx_menu_root', '公众号配置', '/weixin/config', 'weixin/config/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('wx_menu_guide', 'wx_menu_root', '使用说明', '/weixin/guide', 'weixin/guide/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM sys_permission p
WHERE p.id LIKE 'wx_menu_%';
