# 码上 Offer 后端模块规划（JeecgBoot 单体）

> 对应鸿蒙 App：`/Users/xiaobai/DevEcoStudioProjects/mianshi`  
> 后端工程：`jeecg-boot` 单体，主启动 `jeecg-system-start`（context-path: `/jeecg-boot`）  
> App 远程 Base：`https://api.example.com/code-offer` → 实际映射为 `/jeecg-boot/api/...`

千问API：
base-url: ${LLM_BASE_URL:https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1}
model-name: ${LLM_MODEL_NAME:qwen3.8-max}
api-key: ${LLM_API_KEY:}

AI功能用agentscope java2:
https://java.agentscope.io/v2/zh/intro.html
按正常小公司实际的开发规范进行开发ai功能
---

## 一、模块划分

按 `jeecg-module-user` / `jeecg-module-ai` 同级拆分（不要放到 `jeecg-boot-module`）：

```
jeecg-module-ai/                         # AI 能力（AgentScope Java 2）
├── jeecg-module-ai-api/                 # Feign / DTO / SPI
└── jeecg-module-ai-biz/
    ├── config/AgentScopeProperties.java
    ├── config/AgentScopeConfiguration.java   # OpenAIChatModel + HarnessAgent
    ├── controller/AiChatController.java      # POST /api/ai/chat  Flux SSE
    └── resources/application-agentscope.yml

jeecg-module-mianshi/                    # 题库 / 学习业务
├── jeecg-module-mianshi-api/
└── jeecg-module-mianshi-biz/
    └── controller/app/
        ├── CoQuestionAppController.java
        └── CoCategoryAppController.java
```

**接入单体**：在 `jeecg-system-biz/pom.xml`：

```xml
<dependency>
  <groupId>org.jeecg</groupId>
  <artifactId>jeecg-module-ai-biz</artifactId>
  <version>${jeecgboot.version}</version>
</dependency>
<dependency>
  <groupId>org.jeecg</groupId>
  <artifactId>jeecg-module-mianshi-biz</artifactId>
  <version>${jeecgboot.version}</version>
</dependency>
```

LLM 配置见 `application-agentscope.yml`，密钥用环境变量 `LLM_API_KEY`，不要写进仓库。

---

## 二、子域与 App 页面对照

| 子域 | 包路径 | App 页面 | 核心表 |
|------|--------|----------|--------|
| 用户认证 | `auth` | 我的 / 登录 / 设置 | `co_app_user` |
| 题库内容 | `question` | 首页 / 题库 / 搜索 / 详情 | `co_category`, `co_question` |
| 学习行为 | `study` | 首页 / 学习 | `co_user_study_daily`, `co_user_checkin`, `co_user_weak_topic`, `co_user_question_progress` |
| 收藏 | `favorite` | 我的 / 题目详情 | `co_user_favorite` |
| 简历 | `resume` | 我的 / AI 面试 | `co_resume` |
| AI 助手 | `aichat` | 题目详情悬浮助手 | `co_ai_chat_session`, `co_ai_chat_message` |
| 模拟面试 | `interview` | AI 面试 | `co_interview_session`, `co_interview_message`, `co_interview_report`, `co_interview_question` |

本地 Markdown 题库仍由 App `rawfile/docs` 离线加载，**不入库**；远程分类与题目走 `co_*` 表。

---

## 三、App API 设计（与客户端对齐）

### P0 — 已实现路径（App 已调用）

| 方法 | 路径 | Controller | 说明 |
|------|------|------------|------|
| GET | `/api/categories` | CoCategoryAppController | 分类列表（首页/题库/全部） |
| GET | `/api/questions/hot?limit=` | CoQuestionAppController | 热门推荐 |
| GET | `/api/questions?categoryId=` | CoQuestionAppController | 分类题目列表 |
| GET | `/api/questions/{id}` | CoQuestionAppController | 题目详情 |
| GET | `/api/questions/search?q=` | CoQuestionAppController | 关键词搜索 |
| POST | `/api/ai/chat` | AiChatController | 题目 AI 问答（SSE Flux 流式） |

统一响应：

```json
{ "success": true, "code": 200, "message": "", "result": {} }
```

### P1 — 用户 / 简历 / 学习

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/huawei` | 华为账号登录，返回 JWT |
| GET | `/api/user/profile` | 当前用户信息 |
| POST | `/api/resume/upload` | 简历上传（multipart） |
| GET | `/api/resume/current` | 当前用户简历 |
| DELETE | `/api/resume/{id}` | 删除简历 |
| GET | `/api/user/favorites` | 收藏列表 |
| POST | `/api/user/favorites` | 添加收藏 |
| DELETE | `/api/user/favorites/{questionId}` | 取消收藏 |
| GET | `/api/user/study/today` | 今日学习统计 |
| GET | `/api/user/study/calendar?year=&month=` | 打卡日历 |
| GET | `/api/user/study/weak-topics` | 薄弱知识点 |
| PUT | `/api/user/progress/{questionId}` | 更新掌握度 |

### P2 — 模拟面试（对接 AgentScope / airag）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/interview/sessions` | 创建会话（岗位/经验/难度/简历） |
| POST | `/api/interview/sessions/{id}/messages` | 提交回答，返回面试官回复 |
| GET | `/api/interview/sessions/{id}` | 会话详情 + 消息列表 |
| GET | `/api/interview/sessions/{id}/report` | 面试报告 |
| GET | `/api/interview/sessions` | 历史面试列表 |

---

## 四、与 JeecgBoot 内置能力的关系

| 能力 | 方案 |
|------|------|
| 管理后台 CRUD | `jeecg-module-mianshi` Admin Controller + `jeecgboot-vue3/src/views/mianshi` |
| 文件存储 | Jeecg `CommonController` / OSS / MinIO，简历 `file_url` 存路径 |
| AI 问答 / 面试 | 复用 `jeecg-boot-module-airag`，`co_interview_session.airag_app_id` 关联 |
| 鉴权 | App 端独立 JWT（`co_app_user`），与 `sys_user` 分离 |
| 字典 | 岗位/难度等可用 `sys_dict` 维护，App 也可先写死枚举 |

---

## 五、数据库脚本

| 文件 | 说明 |
|------|------|
| `db/mianshi/co_mianshi_init.sql` | 全量建表 + 种子数据（可手动执行） |
| `db/mianshi/co_collect.sql` | 智能采集 `co_collect_task` + 知识库 `co_material`（仅脚本，应用不执行） |
| `db/mianshi/co_mianshi_admin_menu.sql` | 管理后台菜单 + 授权 admin |
| `jeecg-system-start/.../flyway/sql/mysql/V3.9.2_1__mianshi_init_db.sql` | Flyway 建表 |
| `jeecg-system-start/.../flyway/sql/mysql/V3.9.2_2__mianshi_admin_menu.sql` | Flyway 菜单 |

表前缀：`co_`（Code Offer）

---

## 六、实施顺序建议

1. **执行 SQL** → 建表 + 种子分类/题目  
2. **创建 `jeecg-module-mianshi-biz`** → 实体 / Mapper / Service  
3. **实现 P0 API** → 替换 App Mock 降级  
4. **华为登录 + JWT** → `co_app_user`  
5. **简历上传 + 解析任务** → `co_resume`  
6. **学习行为同步** → 收藏 / 进度 / 打卡  
7. **面试会话** → 对接 airag Agent，替换本地 `InterviewEngine`  

---

## 七、ER 关系简图

```
co_app_user 1───N co_resume
co_app_user 1───N co_user_favorite ───N co_question
co_app_user 1───N co_user_question_progress ───N co_question
co_app_user 1───N co_user_study_daily
co_app_user 1───N co_user_checkin
co_app_user 1───N co_interview_session 1───N co_interview_message
co_interview_session 1───1 co_interview_report
co_category 1───N co_question
co_question 1───N co_ai_chat_session 1───N co_ai_chat_message
co_interview_session N───1 co_resume (optional)
```
