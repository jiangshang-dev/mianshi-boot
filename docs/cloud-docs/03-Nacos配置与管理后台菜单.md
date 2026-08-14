# 云文档配置说明：Nacos + 管理后台菜单

本文说明 **AI 智能云文档** 上线前，需要在 Nacos 手工创建的配置，以及管理后台功能菜单的创建方式。  
样本文件均在本目录；正式环境请在 Nacos / 菜单管理中手动落库。

---

## 一、前置条件

| 项 | 说明 |
|----|------|
| MySQL | 已执行 `sql/V1.0.0__cd_cloud_docs.sql`（业务表） |
| Nacos | 已能打开控制台（默认 `http://localhost:8848/nacos`，账号 `nacos/nacos`） |
| Group | 统一使用 `DEFAULT_GROUP`（与 JeecgBoot 默认一致） |
| 命名空间 | 与现有微服务一致（dev 一般为空命名空间或你们环境已建的 namespace） |
| 管理后台前端 | 页面已在 `jeecgboot-vue3/src/views/clouddocs/**` |

---

## 二、Nacos 需要添加的配置

### 2.1 配置清单总览

| # | DataId | 格式 | 必填 | 用途 |
|---|--------|------|------|------|
| 1 | `jeecg-gateway-router` 或 `jeecg-gateway-router.json` | JSON | **必填** | 网关路由（把云文档 API 打到各微服务） |
| 2 | `cloud-docs-prompt-polish.txt` | TEXT | **必填** | AI 润色系统提示词（无记忆） |
| 3 | `cloud-docs-prompt-write.txt` | TEXT | **必填** | AI 帮写系统提示词（无记忆） |
| 4 | `cloud-docs-prompt-chat.txt` | TEXT | **必填** | 文档对话系统提示词（有会话） |
| 5 | `cloud-docs-prompt-bitable.txt` | TEXT | **必填** | 多维表格 AI 搭建提示词（无记忆） |
| 6 | `jeecg-cloud-docs-dev.yaml`（可选） | YAML | 建议 | Mongo / ES / LLM / 提示词开关等业务覆盖配置 |

> 若你们网关 `data-type: database`（走 `sys_gateway_route` 表），则 **不必** 改 Nacos 路由文件，改为在库里插入路由或后台「网关路由」菜单维护；样本仍见 `gateway/cd_gateway_routes.json`。

---

### 2.2 网关路由（必填之一）

**样本文件：** [`gateway/cd_gateway_routes.json`](./gateway/cd_gateway_routes.json)

#### 方式 A：Nacos 配置中心（`data-type: nacos`）

1. 打开 Nacos → **配置管理 → 配置列表 → 创建配置**
2. 填写：
   - **Data ID**：`jeecg-gateway-router.json`（以你们现网已有 DataId 为准；有的环境是 `jeecg-gateway-router`）
   - **Group**：`DEFAULT_GROUP`
   - **配置格式**：`JSON`
3. 若已有旧路由：把样本中的数组元素 **追加合并** 进现有 JSON 数组，不要整文件覆盖丢掉其它业务路由
4. 发布后重启或触发网关刷新（Jeecg 通常会监听 Redis 刷新主题；也可重启 `jeecg-cloud-gateway`）

路由与服务对应关系：

| 路径前缀 | 目标服务 `spring.application.name` | 端口（cloud-start） |
|----------|--------------------------------------|-------------------|
| `/user/**`、`/sys/fd/user/**` 等 | `jeecg-user` | 7003 |
| `/docs/**`、`/sys/cd/node/**`、`/sys/cd/space/**`、`/sys/cd/template/**` | `jeecg-docs` | 7004 |
| `/bitable/**`、`/sys/cd/bitable/**` | `jeecg-bitable` | 7005 |
| `/convert/**`、`/sys/cd/convert/**` | `jeecg-convert` | 7006 |
| `/search/docs/**` | `jeecg-search` | 7007 |
| `/agent/docs/**` | `jeecg-agent` | 7008 |

#### 方式 B：数据库路由（`data-type: database`）

1. 打开管理后台 → **系统监控 / 网关路由**（以你们菜单名为准）
2. 按 `gateway/cd_gateway_routes.json` 逐条新增，或执行等价 SQL 写入 `sys_gateway_route`
3. 刷新网关缓存

#### 自检

```bash
# 服务已注册
# Nacos → 服务管理 → 服务列表 应能看到：
# jeecg-docs / jeecg-bitable / jeecg-convert / jeecg-search / jeecg-agent

# 网关代理（示例）
curl -i http://127.0.0.1:9999/jeecg-boot/docs/node/list?tab=recent
```

---

### 2.3 AI 系统提示词（必填，TEXT）

**样本目录：** [`prompts/`](./prompts/)

每个提示词单独建一条 Nacos 配置：

| DataId | 样本文件 | 说明 |
|--------|----------|------|
| `cloud-docs-prompt-polish.txt` | `prompts/cloud-docs-prompt-polish.txt` | 润色，无记忆、无压缩 |
| `cloud-docs-prompt-write.txt` | `prompts/cloud-docs-prompt-write.txt` | 帮写，无记忆、无压缩 |
| `cloud-docs-prompt-chat.txt` | `prompts/cloud-docs-prompt-chat.txt` | 文档对话，走 HarnessAgent 会话 |
| `cloud-docs-prompt-bitable.txt` | `prompts/cloud-docs-prompt-bitable.txt` | 自然语言建表，输出 JSON |

**创建步骤（每条重复一次）：**

1. Nacos → **配置管理 → 配置列表 → 创建配置**
2. Data ID = 上表 DataId（名称必须一致）
3. Group = `DEFAULT_GROUP`
4. 配置格式 = **TEXT**（不要选 YAML）
5. 配置内容 = 复制对应样本 txt 全文
6. 发布

**可选：在业务 YAML 中声明如何读取提示词**（见下一节 `cloud-docs.prompt`）。  
当前代码支持 classpath 样本回退；正式环境请以 Nacos TEXT 为准，并在 `jeecg-agent` 服务配置里注入/覆盖提示词内容。

---

### 2.4 业务覆盖配置（建议新建）

新建一条 YAML，便于统一改 Mongo、ES、LLM，而不改代码。

- **Data ID**：`jeecg-cloud-docs-dev.yaml`（prod 可建 `jeecg-cloud-docs-prod.yaml`）
- **Group**：`DEFAULT_GROUP`
- **格式**：`YAML`

**内容模板（按环境改地址/密钥）：**

```yaml
# ========== 云文档公共覆盖（挂到 docs/bitable/search/agent 的 import 或共享配置）==========
spring:
  data:
    mongodb:
      uri: mongodb://127.0.0.1:27017/jeecg_cloud_docs
    redis:
      host: 127.0.0.1
      port: 6379
      password:
  elasticsearch:
    uris: http://127.0.0.1:9200

# C 端用户服务（docs Feign；微服务模式下可改为 lb://jeecg-user）
cloud-docs:
  user-service-url: http://127.0.0.1:8080/jeecg-boot
  prompt:
    use-sample-fallback: false
    # 正式环境建议把 Nacos TEXT 内容同步到下列字段，或由运维在发布前粘贴进来
    # polish / write / chat / bitable 也可继续只维护独立 TXT DataId，此处留空则用代码回退逻辑
    polish: ""
    write: ""
    chat: ""
    bitable: ""

# AgentScope2（jeecg-agent）
agentscope:
  demo:
    llm:
      base-url: https://api.deepseek.com/v1
      model-name: deepseek-chat
      api-key: 你的密钥
      stream: true
    agent-name: cloud-docs-assistant
    workspace: ./.agentscope/workspace
    redis:
      key-prefix: jeecg-ai:session:
    memory:
      # 文档「对话」可开压缩；润色/帮写代码路径本身不走 Harness 记忆
      compaction-enabled: true
      compaction-trigger-messages: 30
      compaction-keep-messages: 10

jeecg:
  shiro:
    # 公开分享链接等白名单（按需追加）
    excludeUrls: /docs/share/public/**
```

**如何让服务读到该配置：**

1. 在各 `*-cloud-start` 的 `application.yml` 的 `spring.config.import` 中增加一行，例如：
   ```yaml
   spring:
     config:
       import:
         - optional:nacos:jeecg.yaml
         - optional:nacos:jeecg-dev.yaml
         - optional:nacos:jeecg-cloud-docs-dev.yaml
   ```
2. 或把上述片段直接合并进现有 `jeecg-dev.yaml`（改动面更大，需评审）。

服务与配置关注点：

| 服务 | 重点配置 |
|------|----------|
| `jeecg-docs` | MySQL、Redis、MongoDB、`cloud-docs.user-service-url` |
| `jeecg-bitable` | MySQL、MongoDB |
| `jeecg-convert` | MySQL、Redis、上传目录/OSS |
| `jeecg-search` | Elasticsearch |
| `jeecg-agent` | `agentscope.demo.*`、提示词、Redis |

---

### 2.5 与现有公共配置的关系

以下一般 **已在** `jeecg.yaml` / `jeecg-dev.yaml` 中，云文档复用即可，无需重复建：

- MySQL 数据源  
- Redis  
- OSS / MinIO / 本地上传  
- Nacos 服务发现  

云文档 **额外** 依赖：

- MongoDB（正文、多维表格行）  
- Elasticsearch（检索 + RAG 向量）  
- 上述网关路由 + 4 条提示词  

---

## 三、管理后台功能菜单

前端页面路径（已存在）：

```
jeecgboot-vue3/src/views/clouddocs/
  space/index.vue      # 空间管理
  node/index.vue       # 文档节点
  convert/index.vue    # 导入导出任务
  bitable/index.vue    # 多维表格
  template/index.vue   # 模板管理
```

有两种创建方式：**推荐 SQL 一键导入**，或 **菜单管理界面手工建**。

---

### 3.1 方式一：执行菜单 SQL（推荐）

**脚本：** [`sql/cd_admin_menu.sql`](./sql/cd_admin_menu.sql)

1. 在 MySQL（`jeecg-boot` 库）执行该脚本  
2. 给管理员角色授权（二选一）：

**SQL 授权示例：**

```sql
-- 将 role_id 换成你们环境的 admin 角色 ID
-- 常见默认：f6817f48af4fb3af11b9e8bf182f966b
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT REPLACE(UUID(),'-',''), 'f6817f48af4fb3af11b9e8bf182f966b', id
FROM sys_permission
WHERE id LIKE '3100100000000000%';
```

**界面授权：**

1. 登录管理后台  
2. **系统管理 → 角色管理 → admin → 授权**  
3. 勾选「云文档运营」整棵树 → 保存  

3. **退出重新登录**（或清缓存），左侧应出现「云文档运营」

#### 菜单结构对照表

| 菜单名称 | 类型 | 前端路由 path | 前端组件 component | 权限标识 |
|----------|------|---------------|--------------------|----------|
| 云文档运营 | 一级目录 | `/clouddocs` | `layouts/default/index` | — |
| 空间管理 | 菜单 | `/clouddocs/space` | `clouddocs/space/index` | — |
| 编辑空间 | 按钮 | — | — | `cd:space:edit` |
| 删除空间 | 按钮 | — | — | `cd:space:delete` |
| 文档节点 | 菜单 | `/clouddocs/node` | `clouddocs/node/index` | — |
| 删除文档 | 按钮 | — | — | `cd:node:delete` |
| 导入导出任务 | 菜单 | `/clouddocs/convert` | `clouddocs/convert/index` | — |
| 多维表格 | 菜单 | `/clouddocs/bitable` | `clouddocs/bitable/index` | — |
| 模板管理 | 菜单 | `/clouddocs/template` | `clouddocs/template/index` | — |

一级目录建议：`redirect` = `/clouddocs/space`，图标 `ant-design:cloud-outlined`。

---

### 3.2 方式二：菜单管理界面手工创建

路径：**系统管理 → 菜单管理 → 新增**

#### ① 一级目录「云文档运营」

| 字段 | 填写值 |
|------|--------|
| 菜单类型 | 一级菜单 / 目录 |
| 菜单名称 | 云文档运营 |
| 菜单路径 | `/clouddocs` |
| 前端组件 | `layouts/default/index` |
| 默认跳转 | `/clouddocs/space` |
| 排序 | 6（按你们现有菜单调整） |
| 图标 | `ant-design:cloud-outlined` |
| 是否路由 | 是 |

#### ② 子菜单（在「云文档运营」下逐个新增）

**空间管理**

| 字段 | 值 |
|------|----|
| 菜单类型 | 子菜单 |
| 上级菜单 | 云文档运营 |
| 菜单名称 | 空间管理 |
| 菜单路径 | `/clouddocs/space` |
| 前端组件 | `clouddocs/space/index` |
| 是否缓存 | 是 |

**文档节点**

| 字段 | 值 |
|------|----|
| 菜单路径 | `/clouddocs/node` |
| 前端组件 | `clouddocs/node/index` |

**导入导出任务**

| 字段 | 值 |
|------|----|
| 菜单路径 | `/clouddocs/convert` |
| 前端组件 | `clouddocs/convert/index` |

**多维表格**

| 字段 | 值 |
|------|----|
| 菜单路径 | `/clouddocs/bitable` |
| 前端组件 | `clouddocs/bitable/index` |

**模板管理**

| 字段 | 值 |
|------|----|
| 菜单路径 | `/clouddocs/template` |
| 前端组件 | `clouddocs/template/index` |

#### ③ 按钮权限（可选，挂在对应子菜单下）

| 上级 | 名称 | 授权标识 |
|------|------|----------|
| 空间管理 | 编辑空间 | `cd:space:edit` |
| 空间管理 | 删除空间 | `cd:space:delete` |
| 文档节点 | 删除文档 | `cd:node:delete` |

菜单类型选 **按钮/权限**，无需填组件路径。

#### ④ 授权与刷新

1. **角色管理** 给 admin（及运营角色）勾选上述菜单  
2. 重新登录管理后台  
3. 若页面 404：确认组件路径是 `clouddocs/xxx/index`（相对 `src/views/`），且前端已重新 `pnpm dev` / 构建  

---

### 3.3 菜单与后端接口对照

| 菜单 | 管理端接口前缀 | 微服务 |
|------|----------------|--------|
| 空间管理 | `/sys/cd/space/**` | `jeecg-docs` |
| 文档节点 | `/sys/cd/node/**` | `jeecg-docs` |
| 模板管理 | `/sys/cd/template/**` | `jeecg-docs` |
| 多维表格 | `/sys/cd/bitable/**` | `jeecg-bitable` |
| 导入导出任务 | `/sys/cd/convert/**` | `jeecg-convert` |

若菜单能打开但接口 404：优先查 **网关路由是否生效**、对应服务是否在 Nacos 注册。

---

## 四、推荐落地顺序（Checklist）

- [ ] 1. 执行业务表 SQL：`sql/V1.0.0__cd_cloud_docs.sql`
- [ ] 2. 启动 MongoDB、ES、Redis、MySQL
- [ ] 3. Nacos：合并/发布网关路由（或库表路由）
- [ ] 4. Nacos：创建 4 条 `cloud-docs-prompt-*.txt`
- [ ] 5. Nacos：创建 `jeecg-cloud-docs-dev.yaml`（Mongo/ES/LLM），并让各服务 import
- [ ] 6. 启动 gateway → system → user → docs / bitable / convert / search / agent
- [ ] 7. 执行 `sql/cd_admin_menu.sql` 或手工建菜单 + 角色授权
- [ ] 8. 管理后台登录验证左侧「云文档运营」
- [ ] 9. C 端联调 `/docs`、`/bitable`、`/convert`、`/agent/docs/stream`

---

## 五、常见问题

**Q：提示词改了不生效？**  
A：确认 DataId 完全一致、Group 为 `DEFAULT_GROUP`；`jeecg-agent` 已重启或配置已刷新；`use-sample-fallback` 为 false 时需保证 YAML/Nacos 中有内容。

**Q：菜单有了页面空白？**  
A：组件路径写错（必须是 `clouddocs/space/index` 这种，不要加 `src/views/` 前缀）；或未重新编译前端。

**Q：接口 503 / No servers available？**  
A：对应微服务未启动或未注册到 Nacos；核对 `spring.application.name` 是否与路由 `lb://` 一致。

**Q：路由配了仍走错服务？**  
A：检查 order（数字越小优先级越高，样本用负数）；Path 是否与前端请求带 `/jeecg-boot` 前缀冲突（以你们网关 StripPrefix 规则为准）。
