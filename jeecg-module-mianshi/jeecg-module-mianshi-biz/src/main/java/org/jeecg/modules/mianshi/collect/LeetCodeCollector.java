package org.jeecg.modules.mianshi.collect;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
public class LeetCodeCollector implements QuestionCollector {

    private static final String LIST_QUERY = """
            query problemsetQuestionList($categorySlug: String, $limit: Int, $skip: Int, $filters: QuestionListFilterInput) {
              problemsetQuestionList(
                categorySlug: $categorySlug
                limit: $limit
                skip: $skip
                filters: $filters
              ) {
                total
                questions {
                  difficulty
                  frontendQuestionId
                  paidOnly
                  title
                  titleCn
                  titleSlug
                  topicTags { name slug nameTranslated }
                }
              }
            }
            """;

    private static final String DETAIL_QUERY = """
            query questionDetail($titleSlug: String!) {
              question(titleSlug: $titleSlug) {
                title
                titleSlug
                translatedTitle
                translatedContent
                content
                difficulty
                topicTags { name nameTranslated }
              }
            }
            """;

    @Override
    public String name() {
        return "leetcode";
    }

    @Override
    public List<CollectRawItem> collect(CollectContext ctx) {
        String origin = StringUtils.defaultIfBlank(ctx.getProperties().getLeetcodeOrigin(), "https://leetcode.cn").replaceAll("/$", "");
        String endpoint = origin + "/graphql";
        Map<String, String> headers = Map.of(
                "Origin", origin,
                "Referer", origin + "/",
                "Accept", "application/json"
        );
        JSONObject filters = new JSONObject();
        List<String> keys = CollectTextUtil.splitKeywords(ctx.getKeyword());
        String searchKey = keys.isEmpty() ? "" : keys.get(0);
        if (StringUtils.isNotBlank(searchKey)) {
            filters.put("searchKeywords", searchKey);
        } else if (!isAlgoCategory(ctx.getCategory().getName())) {
            ctx.note("力扣已跳过：分类「" + ctx.getCategory().getName() + "」不是算法题，请改用开源题库");
            return List.of();
        }
        JSONArray questions = listQuestions(ctx.getHttp(), endpoint, headers, ctx.getLimit(), filters);
        if ((questions == null || questions.isEmpty()) && filters.isEmpty() && isAlgoCategory(ctx.getCategory().getName())) {
            questions = listQuestions(ctx.getHttp(), endpoint, headers, ctx.getLimit(), new JSONObject());
        }
        if (questions == null) {
            questions = new JSONArray();
        }
        List<CollectRawItem> items = new ArrayList<>();
        for (int i = 0; i < questions.size() && items.size() < ctx.getLimit(); i++) {
            JSONObject row = questions.getJSONObject(i);
            if (row.getBooleanValue("paidOnly")) {
                continue;
            }
            String slug = row.getString("titleSlug");
            String title = StringUtils.defaultIfBlank(row.getString("titleCn"), row.getString("title"));
            if (StringUtils.isAnyBlank(slug, title)) {
                continue;
            }
            List<String> tags = new ArrayList<>();
            JSONArray topicTags = row.getJSONArray("topicTags");
            if (topicTags != null) {
                for (int t = 0; t < topicTags.size(); t++) {
                    JSONObject tag = topicTags.getJSONObject(t);
                    String tagName = StringUtils.defaultIfBlank(
                            tag.getString("nameTranslated"),
                            StringUtils.defaultIfBlank(tag.getString("translatedName"), tag.getString("name")));
                    if (StringUtils.isNotBlank(tagName)) {
                        tags.add(tagName);
                    }
                }
            }
            String content = fetchDetail(ctx.getHttp(), endpoint, headers, origin, slug);
            if (StringUtils.isBlank(content)) {
                content = "力扣 " + row.getString("frontendQuestionId") + "：" + title
                        + "\n\n难度：" + row.getString("difficulty")
                        + "\n标签：" + String.join("，", tags);
            }
            CollectRawItem item = new CollectRawItem();
            item.setSource(name());
            item.setSourceKey(slug);
            String fid = StringUtils.defaultString(row.getString("frontendQuestionId"));
            item.setTitle((fid.isEmpty() ? title : fid + ". " + title).trim());
            item.setContent(content);
            item.setSourceUrl(origin + "/problems/" + slug + "/");
            item.setDifficulty(row.getString("difficulty"));
            item.setTags(tags);
            item.setKnowledgePoints(tags.size() > 8 ? tags.subList(0, 8) : tags);
            if (!CollectTextUtil.containsKeyword(item, ctx.getKeyword())
                    && StringUtils.isNotBlank(ctx.getKeyword())) {
                continue;
            }
            items.add(item);
        }
        ctx.note("力扣整理出 " + items.size() + " 题");
        return items;
    }

    private JSONArray listQuestions(CollectHttp http, String endpoint, Map<String, String> headers, int limit, JSONObject filters) {
        JSONObject payload = new JSONObject();
        payload.put("query", LIST_QUERY);
        JSONObject vars = new JSONObject();
        vars.put("categorySlug", "");
        vars.put("skip", 0);
        vars.put("limit", Math.min(limit, 100));
        vars.put("filters", filters);
        payload.put("variables", vars);
        String body = http.postJson(endpoint, payload.toJSONString(), headers);
        if (StringUtils.isBlank(body)) {
            return new JSONArray();
        }
        try {
            JSONObject data = JSON.parseObject(body).getJSONObject("data");
            if (data == null) {
                return new JSONArray();
            }
            JSONObject list = data.getJSONObject("problemsetQuestionList");
            return list == null ? new JSONArray() : list.getJSONArray("questions");
        } catch (Exception e) {
            log.warn("解析力扣列表失败: {}", e.getMessage());
            return new JSONArray();
        }
    }

    private String fetchDetail(CollectHttp http, String endpoint, Map<String, String> headers, String origin, String slug) {
        JSONObject payload = new JSONObject();
        payload.put("query", DETAIL_QUERY);
        JSONObject vars = new JSONObject();
        vars.put("titleSlug", slug);
        payload.put("variables", vars);
        Map<String, String> detailHeaders = new java.util.HashMap<>(headers);
        detailHeaders.put("Referer", origin + "/problems/" + slug + "/");
        String body = http.postJson(endpoint, payload.toJSONString(), detailHeaders);
        if (StringUtils.isBlank(body)) {
            return "";
        }
        try {
            JSONObject q = JSON.parseObject(body).getJSONObject("data").getJSONObject("question");
            if (q == null) {
                return "";
            }
            return CollectTextUtil.htmlToMarkdown(StringUtils.defaultIfBlank(q.getString("translatedContent"), q.getString("content")));
        } catch (Exception e) {
            return "";
        }
    }

    private boolean isAlgoCategory(String name) {
        return "算法".equals(name) || "力扣".equals(name) || "数据结构".equals(name);
    }
}
