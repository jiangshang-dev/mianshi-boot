# 码上 Offer · 服务端

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](./LICENSE)
[![JDK](https://img.shields.io/badge/JDK-21-orange.svg)](https://github.com/jiangshang-dev/mianshi-boot)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.5-brightgreen.svg)](https://github.com/jiangshang-dev/mianshi-boot)
[![JeecgBoot](https://img.shields.io/badge/base-JeecgBoot%203.9.2-success.svg)](https://github.com/jeecgboot/JeecgBoot)
[![Stars](https://img.shields.io/github/stars/jiangshang-dev/mianshi-boot?style=social)](https://github.com/jiangshang-dev/mianshi-boot)

码上 Offer 的服务端。鸿蒙 App 和 PC 网站共用这里的 App 接口与 `co_app_user`；管理后台走另一套运营账号。底层基于 JeecgBoot 3.9.2 单体模式，业务按模块拆开，不把面试逻辑塞进系统模块。

当前版本与鸿蒙端对齐：**App 1.2.0**。

## 使用约定

源码公开，供阅读和二次开发。请先 Star，再克隆。

1. 打开 [mianshi-boot](https://github.com/jiangshang-dev/mianshi-boot)，点右上角 **Star**。
2. Star 完成后再执行 `git clone`。
3. 不准备 Star 的，请不要克隆本仓库。

鸿蒙端、PC 网站和管理后台是另外三个仓库。要用哪一端，就先给哪一端 Star。

| 端 | 仓库 | 什么时候 Star |
| --- | --- | --- |
| 鸿蒙 App | [jiangshang-dev/mianshi](https://github.com/jiangshang-dev/mianshi) | 阅读或编译客户端之前 |
| PC 网站 | [jiangshang-dev/mianshi-pc-views](https://github.com/jiangshang-dev/mianshi-pc-views) | 阅读或启动 PC 站之前 |
| 服务端（本仓库） | [jiangshang-dev/mianshi-boot](https://github.com/jiangshang-dev/mianshi-boot) | 阅读或启动服务端之前 |
| 管理后台 | [jiangshang-dev/mianshi-views](https://github.com/jiangshang-dev/mianshi-views) | 阅读或启动后台之前 |

## 四端怎么配合

```text
鸿蒙 App                         PC 网站
同一套 co_app_user / 同一套 /api
        \                              /
         \                            /
          +-------- 本仓库 ----------+
          Spring Boot 3  /jeecg-boot
          MySQL · Redis · AgentScope
                       |
                 管理后台
                 另一套账号 sys_user
```

| 调用方 | 鉴权 | 典型路径 |
| --- | --- | --- |
| 鸿蒙 App | JWT，用户表 `co_app_user` | `/jeecg-boot/api/**` |
| PC 网站 | 与 App 同一套用户。请求头 `X-Login-Device: PC Web`，登录参数 `clientSource=pc` | `/jeecg-boot/api/**`、`/jeecg-boot/user/**` |
| 管理后台 | JeecgBoot 会话，账号表 `sys_user` | `/jeecg-boot/sys/**` 与各业务 Admin 接口 |

本地默认地址：

| 服务 | 地址 |
| --- | --- |
| 接口根路径 | `http://localhost:8080/jeecg-boot` |
| 接口文档 | `http://localhost:8080/jeecg-boot/doc.html` |
| PC 网站 | `http://localhost:5173` |
| 管理后台 | `http://localhost:3100` |
| 后台初始化账号 | `admin` / `123456`（只用于管理后台，登录后请立刻修改） |

## 能力范围

### 题库与学习

- 分类、专题、题目、搜索、详情
- 评论、纠错、收藏
- 学习进度、打卡、今日统计、薄弱知识点
- 后台可维护题目、分类、举报和采集素材

### AI

基于 AgentScope Java 2，模型走 OpenAI 兼容接口，密钥只从环境变量读取。

- 题目助手：`POST /api/ai/chat`，SSE 流式输出
- 模拟面试：会话、问答、面试题、报告
- 答案润色
- 听题记录
- 调用额度

### 用户与运营

- App 用户、简历、站内信、意见反馈
- 内容举报、客服会话
- 会员方案、开通记录、支付订单、积分流水
- 商城类目、商品、订单、收货地址

### 内容与练习

- 博客、书籍、论坛
- 在线编程：题目、标签、代码模板、测试用例、提交、题解、每日一题、AI 评测

### 平台底座

保留 JeecgBoot 的组织权限、数据字典、菜单、定时任务、文件上传和代码生成。面试业务不依赖在线表单才能运行，后台页面在 [mianshi-views](https://github.com/jiangshang-dev/mianshi-views) 的 `src/views/mianshi`。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 | Java 21 |
| 框架 | Spring Boot 3.5.5 |
| 持久层 | MyBatis-Plus 3.5.12，Druid |
| 安全 | Apache Shiro 2.0.5，JWT |
| 数据库 | MySQL 8，库名 `mianshi` |
| 缓存 | Redis |
| AI | AgentScope Java 2.0.0-RC4 |
| 接口文档 | Knife4j 4.5.0 |
| 底座 | JeecgBoot 3.9.2 单体 |

推荐以单体方式启动 `jeecg-system-start`。`jeecg-server-cloud` 是 JeecgBoot 自带的微服务工程，日常开发和联调不需要它。

## 模块

```text
jeecg-module-system/jeecg-system-start   启动入口
jeecg-module-mianshi                     题库、学习、面试、简历、听题
jeecg-module-ai                          AgentScope 对话
jeecg-module-member                      会员
jeecg-module-pay                         支付
jeecg-module-mall                        商城
jeecg-module-blog                        博客
jeecg-module-forum                       论坛
jeecg-module-book                        书籍
jeecg-module-search                      搜索
jeecg-module-customer-service            客服
jeecg-module-user                        用户扩展
jeecg-boot-weixin                        微信
db/jeecgboot-mysql-5.7.sql               平台基线
db/mianshi/                              业务 SQL
```

业务表统一使用 `co_` 前缀。

## 环境

| 依赖 | 版本 |
| --- | --- |
| JDK | 21 |
| Maven | 3.8+ |
| MySQL | 8.x |
| Redis | 6+ |
| PC 网站 | Node.js 20+，npm。见 [mianshi-pc-views](https://github.com/jiangshang-dev/mianshi-pc-views) |
| 管理后台 | Node.js 20+，pnpm。见 [mianshi-views](https://github.com/jiangshang-dev/mianshi-views) |

`dev` 配置还会连接本机 RabbitMQ `localhost:5672`（`admin` / `admin`）和 Elasticsearch `localhost:9200`。这两项在 `application-dev.yml` 里是开启的，本地要先准备好，或者按自己的环境改掉。

## 启动

仓库里的 `spring.profiles.active` 默认是 `prod`。本地请显式使用 `dev`。

### 1. 建库

```sql
CREATE DATABASE IF NOT EXISTS mianshi
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
```

先导入平台基线，再导入业务表和后台菜单：

```bash
mysql -uroot -p mianshi < db/jeecgboot-mysql-5.7.sql
mysql -uroot -p mianshi < db/mianshi/co_mianshi_init.sql
mysql -uroot -p mianshi < db/mianshi/co_mianshi_admin_menu.sql
```

会员、支付、商城、社区、书籍、客服等脚本都在 `db/mianshi/`，文件名以 `co_` 开头，用到哪个模块就导入哪个。

### 2. 环境变量

`application-dev.yml` 已给出本机默认值。模型密钥没有安全的默认值，启动 AI 功能前必须自己设置，不要把 Key 写进仓库。

```bash
export MYSQL_HOST=127.0.0.1
export MYSQL_DB=mianshi
export MYSQL_USER=root
export MYSQL_PASSWORD=123456

export REDIS_HOST=127.0.0.1
export REDIS_PORT=6379

export LLM_BASE_URL=https://your-openai-compatible-endpoint/v1
export LLM_MODEL_NAME=your-model
export LLM_API_KEY=your-key
```

### 3. 运行

IDE 运行主类 `org.jeecg.JeecgSystemApplication`，Active profiles 填 `dev`。

或在仓库根目录：

```bash
mvn -pl jeecg-module-system/jeecg-system-start -am spring-boot:run \
  -Dspring-boot.run.profiles=dev
```

起来之后：

- 接口文档：<http://localhost:8080/jeecg-boot/doc.html>
- PC 网站：按 [mianshi-pc-views](https://github.com/jiangshang-dev/mianshi-pc-views) 启动，打开 <http://localhost:5173>
- 管理后台：按 [mianshi-views](https://github.com/jiangshang-dev/mianshi-views) 启动，打开 <http://localhost:3100>
- 后台账号：`admin` / `123456`。PC 和鸿蒙不要用这个账号

### 4. 接上鸿蒙端和 PC

两端的接口根路径都指向 `http://<你的机器>:8080/jeecg-boot`。分类、题目、搜索、AI 问答走 `/api/**`。PC 另外使用 `/user/auth` 做注册和登录。

- 鸿蒙工程：[mianshi](https://github.com/jiangshang-dev/mianshi)
- PC 工程：[mianshi-pc-views](https://github.com/jiangshang-dev/mianshi-pc-views)

## 配置位置

| 文件 | 作用 |
| --- | --- |
| `jeecg-module-system/jeecg-system-start/src/main/resources/application.yml` | 当前激活的 profile |
| `application-dev.yml` | 本地数据源、Redis、RabbitMQ |
| `config/dev/application-server.yml` | 端口 `8080`，上下文 `/jeecg-boot` |
| `application-agentscope.yml` | 模型地址、模型名、超时。密钥用 `LLM_API_KEY` |

生产环境单独使用 `prod`，不要把本地密码和模型密钥提交到公开分支。

## App 接口一览

统一响应：

```json
{ "success": true, "code": 200, "message": "", "result": {} }
```

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/categories` | 分类 |
| GET | `/api/questions` | 按分类取题目 |
| GET | `/api/questions/hot` | 热门题 |
| GET | `/api/questions/{id}` | 题目详情 |
| GET | `/api/questions/search` | 搜索 |
| POST | `/api/ai/chat` | 题目助手，SSE |

学习、收藏、简历、模拟面试等接口与上面同一前缀，按控制器包 `org.jeecg.modules.mianshi.controller.app` 查阅。完整参数以 Knife4j 为准。

## 数据关系

```text
co_category 1──N co_question
co_app_user 1──N co_user_favorite ──N co_question
co_app_user 1──N co_user_question_progress
co_app_user 1──N co_user_checkin
co_app_user 1──N co_resume
co_app_user 1──N co_interview_session 1──N co_interview_message
co_interview_session 1──1 co_interview_report
co_question 1──N co_ai_chat_session 1──N co_ai_chat_message
```

后台管理员走 `sys_user`，不写入 `co_app_user`。

## 许可

本仓库基于 [JeecgBoot](https://github.com/jeecgboot/JeecgBoot) 二次开发，遵循 [Apache License 2.0](./LICENSE)。保留上游版权声明。面试业务代码同样以 Apache 2.0 提供。

使用 JeecgBoot 自带的报表、代码生成等组件时，请同时遵守上游组件各自的许可。
