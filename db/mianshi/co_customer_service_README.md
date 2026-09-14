# 在线客服（WebSocket）

## 1. 执行 SQL

```bash
# 在 MySQL 中执行
jeecg-boot/db/mianshi/co_customer_service.sql
```

包含表 `co_cs_session`、`co_cs_message`，以及管理菜单「用户运营 → 在线客服」。

会话会记录 `client_ip`、`device_info`（来自请求 IP 与 `X-Login-Device` / User-Agent）。已有库重启后端时会由 `CsSchemaInitializer` 自动补字段，也可重新执行本 SQL。

## 生产环境「连接中… / 很慢」

多为 Nginx 未给 WebSocket 开 Upgrade。PC 已加 HTTP 轮询兜底；要真正实时，请按 `mianshi-pc-views/docs/nginx.example.conf` 配置 `/jeecgboot/csSocket/`。

## 2. 重启后端

确认 `jeecg-system-start` 已依赖 `jeecg-module-customer-service-biz` 后重启。

## 3. 接口

用户端（App JWT `Authorization`）：

- `POST /api/cs/session/mine` 获取/创建会话
- `GET /api/cs/session/{id}/messages`
- `POST /api/cs/session/{id}/messages` `{ "content": "..." }`
- `POST /api/cs/session/{id}/close`

管理端（Jeecg Token）：

- `GET /mianshi/cs/session/list`
- `POST /mianshi/cs/session/{id}/claim`
- `POST /mianshi/cs/session/{id}/messages`
- `POST /mianshi/cs/session/{id}/close`

WebSocket：

- 用户：`/csSocket/user/{appUserId}`
- 客服：`/csSocket/agent/{sysUserId}`
- 心跳：发 `ping`，回 `{ "type": "pong" }`
- 聊天：`{ "type":"chat", "sessionId":"...", "content":"..." }`

## 4. 前端

- PC：整站右侧悬浮客服按钮（`CustomerServiceWidget`）
- App：设置 → 在线客服
- 管理后台：码上 Offer → 用户运营 → 在线客服
