package org.jeecg.modules.search.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.es.JeecgElasticsearchTemplate;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.vo.GlobalSearchResultVo;
import org.jeecg.modules.search.vo.SearchHitVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 基于 JeecgElasticsearchTemplate 的 App 全局搜索索引读写
 * （优先使用 Jeecg Boot 内置 ES 组件，不另引官方 ES Client）
 */
@Slf4j
@Service
public class AppSearchService {

    /** ES 索引名 */
    public static final String INDEX = "co_app_search";

    /** ES type（Jeecg 模板路径需要；兼容 7.x） */
    public static final String TYPE = "doc";

    /** Jeecg 内置 ES HTTP 模板；未配置 cluster-nodes 时为 null */
    @Autowired(required = false)
    private JeecgElasticsearchTemplate es;

    /**
     * 消费端：根据 MQ 消息写入或删除 ES 文档
     */
    public void applySync(SearchSyncMessage message) {
        // 无 ES 配置则跳过，避免空指针
        if (es == null) {
            log.warn("JeecgElasticsearchTemplate 未启用，跳过搜索索引同步");
            return;
        }
        // 消息非法则忽略
        if (message == null || StringUtils.isBlank(message.getId()) || StringUtils.isBlank(message.getBizType())) {
            return;
        }
        // 文档 id = 类型_业务id，避免不同业务主键碰撞
        String docId = docId(message.getBizType(), message.getId());
        // 删除动作，或状态不是上架：从索引移除
        if (SearchSyncMessage.ACTION_DELETE.equalsIgnoreCase(message.getAction())
                || message.getStatus() == null
                || message.getStatus() != 1) {
            try {
                es.delete(INDEX, TYPE, docId);
                log.info("ES 删除文档成功 docId={}", docId);
            } catch (Exception e) {
                log.warn("ES 删除文档失败 docId={} err={}", docId, e.getMessage());
            }
            return;
        }
        // 确保索引存在（首次写入时创建）
        ensureIndex();
        // 组装 ES 文档字段
        JSONObject data = new JSONObject();
        data.put("id", message.getId());
        data.put("bizType", message.getBizType());
        data.put("title", StringUtils.defaultString(message.getTitle()));
        data.put("summary", StringUtils.defaultString(message.getSummary()));
        data.put("categoryName", StringUtils.defaultString(message.getCategoryName()));
        data.put("coverUrl", StringUtils.defaultString(message.getCoverUrl()));
        data.put("authorName", StringUtils.defaultString(message.getAuthorName()));
        data.put("tags", StringUtils.defaultString(message.getTags()));
        data.put("status", message.getStatus());
        data.put("searchText", StringUtils.defaultString(message.getSearchText()));
        // upsert
        try {
            es.saveOrUpdate(INDEX, TYPE, docId, data);
            log.info("ES 写入文档成功 docId={}", docId);
        } catch (Exception e) {
            log.error("ES 写入文档失败 docId={} err={}", docId, e.getMessage());
        }
    }

    /**
     * App 全局搜索：多字段匹配，再按类型分桶
     */
    public GlobalSearchResultVo search(String keyword, Integer size) {
        // 返回结构初始化
        GlobalSearchResultVo result = new GlobalSearchResultVo();
        // 记录关键词
        result.setKeyword(StringUtils.defaultString(keyword));
        // 空关键词直接返回空结果
        if (StringUtils.isBlank(keyword)) {
            return result;
        }
        // ES 未启用：返回空（前端可提示）
        if (es == null) {
            log.warn("JeecgElasticsearchTemplate 未启用，搜索返回空结果");
            return result;
        }
        // 限制条数
        int limit = size == null || size < 1 ? 30 : Math.min(size, 50);
        // 转义特殊字符，避免 query_string 解析异常
        String safe = escapeQuery(keyword.trim());
        // multi_match：标题权重更高
        JSONObject multi = new JSONObject();
        multi.put("query", safe);
        multi.put("fields", new String[]{"title^3", "searchText^2", "summary", "categoryName", "tags", "authorName"});
        multi.put("type", "best_fields");
        JSONObject query = new JSONObject();
        query.put("multi_match", multi);
        // 组装完整 search body
        JSONObject body = es.buildQuery(null, query, 0, limit);
        try {
            // 调用 Jeecg ES 搜索
            JSONObject res = es.search(INDEX, TYPE, body);
            // 解析 hits
            List<SearchHitVo> hits = parseHits(res);
            // 填入全部分组
            for (SearchHitVo hit : hits) {
                result.getAll().add(hit);
                if (SearchSyncMessage.TYPE_QUESTION.equals(hit.getType())) {
                    result.getQuestions().add(hit);
                } else if (SearchSyncMessage.TYPE_BOOK.equals(hit.getType())) {
                    result.getBooks().add(hit);
                } else if (SearchSyncMessage.TYPE_BLOG.equals(hit.getType())) {
                    result.getBlogs().add(hit);
                } else if (SearchSyncMessage.TYPE_FORUM.equals(hit.getType())) {
                    result.getForums().add(hit);
                }
            }
        } catch (Exception e) {
            // 索引不存在或 ES 宕机时不抛给前端，返回空列表
            log.warn("ES 搜索失败 keyword={} err={}", keyword, e.getMessage());
        }
        return result;
    }

    /**
     * 解析 ES 返回的 hits.hits 数组
     */
    private List<SearchHitVo> parseHits(JSONObject res) {
        List<SearchHitVo> list = new ArrayList<>();
        if (res == null) {
            return list;
        }
        JSONObject hitsWrap = res.getJSONObject("hits");
        if (hitsWrap == null) {
            return list;
        }
        JSONArray hits = hitsWrap.getJSONArray("hits");
        if (hits == null) {
            return list;
        }
        for (int i = 0; i < hits.size(); i++) {
            JSONObject row = hits.getJSONObject(i);
            if (row == null) {
                continue;
            }
            JSONObject src = row.getJSONObject("_source");
            if (src == null) {
                continue;
            }
            SearchHitVo vo = new SearchHitVo();
            vo.setId(src.getString("id"));
            vo.setType(src.getString("bizType"));
            vo.setTypeLabel(typeLabel(vo.getType()));
            vo.setTitle(src.getString("title"));
            vo.setSummary(src.getString("summary"));
            vo.setCategoryName(src.getString("categoryName"));
            vo.setCoverUrl(src.getString("coverUrl"));
            vo.setAuthorName(src.getString("authorName"));
            list.add(vo);
        }
        return list;
    }

    /**
     * 类型中文标签
     */
    private static String typeLabel(String type) {
        if (SearchSyncMessage.TYPE_QUESTION.equals(type)) {
            return "题目";
        }
        if (SearchSyncMessage.TYPE_BOOK.equals(type)) {
            return "图书";
        }
        if (SearchSyncMessage.TYPE_BLOG.equals(type)) {
            return "专栏";
        }
        if (SearchSyncMessage.TYPE_FORUM.equals(type)) {
            return "广场";
        }
        return "其它";
    }

    /**
     * 文档主键
     */
    public static String docId(String bizType, String id) {
        return bizType + "_" + id;
    }

    /**
     * 索引不存在则创建（忽略已存在异常）
     */
    private void ensureIndex() {
        try {
            if (!es.indexExists(INDEX)) {
                es.createIndex(INDEX);
            }
        } catch (Exception e) {
            log.debug("ensureIndex: {}", e.getMessage());
        }
    }

    /**
     * 简单转义 query_string 特殊字符
     */
    private static String escapeQuery(String raw) {
        // 去掉易引发语法错误的符号
        return raw.replaceAll("[\\\\+\\-\\!\\(\\)\\:\\^\\[\\]\\{\\}~\\*\\?\"|=<>/]", " ").trim();
    }
}
