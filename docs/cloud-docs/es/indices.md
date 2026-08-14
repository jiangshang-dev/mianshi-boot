# Elasticsearch 索引

ES 8.x，中文 IK 可选（无 IK 时用 `standard`）。

## cd_doc_search

```json
{
  "mappings": {
    "properties": {
      "nodeId": { "type": "keyword" },
      "spaceId": { "type": "keyword" },
      "ownerId": { "type": "keyword" },
      "nodeType": { "type": "keyword" },
      "title": { "type": "text", "analyzer": "ik_max_word" },
      "plainText": { "type": "text", "analyzer": "ik_max_word" },
      "updateTime": { "type": "date" }
    }
  }
}
```

## cd_rag_chunk

```json
{
  "mappings": {
    "properties": {
      "nodeId": { "type": "keyword" },
      "chunkIndex": { "type": "integer" },
      "text": { "type": "text" },
      "embedding": {
        "type": "dense_vector",
        "dims": 1024,
        "index": true,
        "similarity": "cosine"
      }
    }
  }
}
```

`dims` 必须与 embedding 模型一致（如 DashScope text-embedding-v3 = 1024）。
