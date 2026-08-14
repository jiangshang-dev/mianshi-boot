# Nacos 系统提示词（样本）

正式环境请在 Nacos 手动创建（Group=`DEFAULT_GROUP`，配置格式=TEXT）。  
代码读取：`cloud-docs.prompt.nacos-data-id.*`（见 `application-docs-ai.yml` 样本）。

| DataId | 用途 | 记忆 |
|--------|------|------|
| `cloud-docs-prompt-polish.txt` | 文档润色 | 否 |
| `cloud-docs-prompt-write.txt` | 帮写续写 | 否 |
| `cloud-docs-prompt-chat.txt` | 文档内对话 | 是（HarnessAgent） |
| `cloud-docs-prompt-bitable.txt` | 自然语言建表 | 否 |

本地开发可把同名 txt 放到 Nacos，内容直接复制本目录文件。
