package org.jeecg.modules.mianshi.collect;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
public class CsdnCollector implements QuestionCollector {

    private static final int MAX_ARTICLE_FETCH = 12;

    @Override
    public String name() {
        return "csdn";
    }

    @Override
    public List<CollectRawItem> collect(CollectContext ctx) {
        List<String> keywords = CollectTextUtil.splitKeywords(ctx.getKeyword());
        if (keywords.isEmpty()) {
            keywords = List.of(ctx.getCategory().getName());
        }
        List<CollectRawItem> items = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        int hit = 0;
        int fetched = 0;
        for (String keyword : keywords) {
            if (items.size() >= ctx.getLimit()) {
                break;
            }
            String query = CollectTextUtil.interviewSearchKeyword(keyword);
            List<JSONObject> articles = search(ctx.getHttp(), query, 1);
            hit += articles.size();
            for (JSONObject row : articles) {
                if (items.size() >= ctx.getLimit()) {
                    break;
                }
                String url = StringUtils.defaultIfBlank(row.getString("url"), row.getString("blog_url"));
                String title = Jsoup.parse(StringUtils.defaultString(
                        StringUtils.defaultIfBlank(row.getString("title"), row.getString("blog_title")))).text();
                if (StringUtils.isAnyBlank(url, title) || !seen.add(url)) {
                    continue;
                }
                if (!CollectTextUtil.isInterviewArticle(title)) {
                    continue;
                }
                String snippet = firstText(row, "body", "digest", "description");
                String md = "";
                if (fetched < MAX_ARTICLE_FETCH) {
                    fetched++;
                    String html = fetchBody(ctx.getHttp(), url);
                    if (StringUtils.isNotBlank(html)) {
                        md = CollectTextUtil.htmlToMarkdown(html);
                    }
                }
                if (md.length() < 80) {
                    md = CollectTextUtil.htmlToMarkdown(snippet);
                }
                List<CollectRawItem> split = CollectTextUtil.extractInterviewItems(md, name(), url, url);
                for (CollectRawItem item : split) {
                    item.getTags().add("CSDN");
                    item.setSourceUrl(url);
                    items.add(item);
                    if (items.size() >= ctx.getLimit()) {
                        break;
                    }
                }
            }
        }
        ctx.note("CSDN 面试文章 " + hit + " 篇，拆出问答 " + items.size() + " 题");
        if (items.isEmpty()) {
            ctx.note("没有拆出问答，请换更具体的面试关键词，例如 Vue 响应式、HashMap");
        }
        return items;
    }

    private List<JSONObject> search(CollectHttp http, String keyword, int page) {
        String url = "https://so.csdn.net/api/v3/search?q="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&t=blog&p=" + page + "&s=0&tm=0&lv=-1&ft=0&l=&u=&ct=-1&pnt=-1&ry=-1&ss=-1&platform=pc";
        String body = http.get(url, Map.of(
                "Referer", "https://so.csdn.net/",
                "Accept", "application/json,text/plain,*/*"
        ));
        List<JSONObject> results = new ArrayList<>();
        if (StringUtils.isBlank(body) || body.charAt(0) == '<') {
            log.warn("CSDN 搜索未返回 JSON keyword={} head={}", keyword, StringUtils.abbreviate(body, 80));
            return results;
        }
        try {
            JSONObject obj = JSON.parseObject(body);
            JSONArray rows = obj.getJSONArray("result_vos");
            if (rows == null && obj.get("data") instanceof JSONObject data) {
                rows = data.getJSONArray("result_vos");
            }
            if (rows == null) {
                return results;
            }
            for (int i = 0; i < rows.size(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (row != null) {
                    results.add(row);
                }
            }
        } catch (Exception e) {
            log.warn("解析 CSDN 搜索失败: {}", e.getMessage());
        }
        return results;
    }

    private String fetchBody(CollectHttp http, String url) {
        String html = http.get(url, Map.of("Referer", "https://so.csdn.net/"));
        if (StringUtils.isBlank(html) || html.charAt(0) != '<') {
            return "";
        }
        Document doc = Jsoup.parse(html);
        Element node = doc.selectFirst("#content_views, article, .blog-content-box");
        if (node == null) {
            return "";
        }
        String text = node.text();
        if (text.contains("登录") && text.length() < 80) {
            return "";
        }
        return node.outerHtml();
    }

    private String firstText(JSONObject row, String... keys) {
        for (String key : keys) {
            String value = row.getString(key);
            if (StringUtils.isNotBlank(value) && value.replace("<em>", "").replace("</em>", "").trim().length() >= 40) {
                return Jsoup.parse(value).text();
            }
        }
        return "";
    }
}
