-- 公众号模板：行业下拉。请手动执行，不要依赖启动自动建表。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS wx_industry (
    id          VARCHAR(32) NOT NULL,
    tenant_id   INT         NULL,
    name        VARCHAR(32) NOT NULL,
    sort_num    INT         NOT NULL DEFAULT 0,
    create_by   VARCHAR(50) NULL,
    create_time DATETIME    NULL,
    update_by   VARCHAR(50) NULL,
    update_time DATETIME    NULL,
    PRIMARY KEY (id),
    KEY idx_wx_industry_tenant (tenant_id)
) COMMENT '公众号模板行业，按租户维护';
