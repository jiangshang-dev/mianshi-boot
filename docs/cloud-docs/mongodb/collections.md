# MongoDB 集合约定

库名建议：`jeecg_cloud_docs`（与 MySQL `jeecg-boot` 分离，避免误操作）。

## cd_doc_content

```json
{
  "_id": "nodeId",
  "nodeId": "雪花ID",
  "revision": 12,
  "title": "未命名文档",
  "docType": "doc",
  "content": { "type": "doc", "content": [ { "type": "paragraph", "content": [] } ] },
  "markdown": "",
  "plainText": "",
  "updateBy": "10001",
  "updateTime": "ISODate"
}
```

## cd_doc_snapshot

```json
{
  "_id": "versionId",
  "nodeId": "",
  "revision": 12,
  "content": {},
  "createBy": "",
  "createTime": "ISODate"
}
```

## cd_bitable_record

```json
{
  "_id": "recordId",
  "appId": "多维表格ID",
  "tableId": "",
  "fields": { "fldxxxx": "文本值" },
  "sortNo": 1,
  "createBy": "",
  "createTime": "ISODate",
  "updateTime": "ISODate",
  "delFlag": 0
}
```

索引：`tableId + delFlag + sortNo`；`appId + tableId`。
