# AI 智能云文档（仿飞书）

本目录为开发交付物：**SQL 脚本**、**Nacos 提示词样本**、架构说明。  
系统提示词正式文件请在 Nacos 中手动创建（DataId 见 `prompts/README.md`），此处仅放样本。

## 文档清单

| 文件 | 说明 |
|------|------|
| [01-架构与微服务拆分.md](./01-架构与微服务拆分.md) | 微服务划分、端口、网关、包规范 |
| [02-存储选型.md](./02-存储选型.md) | MySQL / Redis / MongoDB / ES 使用场景 |
| [03-Nacos配置与管理后台菜单.md](./03-Nacos配置与管理后台菜单.md) | **Nacos 要加哪些配置、后台菜单如何创建（操作手册）** |
| [nacos/jeecg-cloud-docs-dev.yaml.sample](./nacos/jeecg-cloud-docs-dev.yaml.sample) | 可粘贴到 Nacos 的业务 YAML 样本 |
| [sql/V1.0.0__cd_cloud_docs.sql](./sql/V1.0.0__cd_cloud_docs.sql) | 业务表结构（MySQL 8） |
| [sql/cd_admin_menu.sql](./sql/cd_admin_menu.sql) | 管理后台菜单（sys_permission） |
| [gateway/cd_gateway_routes.json](./gateway/cd_gateway_routes.json) | 网关路由，导入 Nacos `jeecg-gateway-router` |
| [prompts/](./prompts/) | AgentScope 系统提示词样本 |
| [mongodb/collections.md](./mongodb/collections.md) | Mongo 集合约定 |
| [es/indices.md](./es/indices.md) | ES 索引与向量字段 |

## 工程路径

- C 端：`feishu-wps-vue`
- 管理后台：`jeecgboot-vue3/src/views/clouddocs`
- 后端：`jeecg-boot` 下 `jeecg-module-docs` / `bitable` / `convert` / `search`，AI 复用 `jeecg-module-ai`

## 本地启动顺序

1. MySQL 执行 `sql/V1.0.0__cd_cloud_docs.sql`、`sql/cd_admin_menu.sql`
2. 启动 Redis、MongoDB、Elasticsearch
3. Nacos：导入网关路由 + 提示词 DataId
4. 启动 `jeecg-cloud-nacos` → `jeecg-cloud-gateway` → `jeecg-system-cloud-start` → **`jeecg-user-cloud-start`** → `docs` / `bitable` / `convert` / `search` / `ai`
5. 管理后台 `pnpm dev`；C 端 `npm install && npm run dev`
