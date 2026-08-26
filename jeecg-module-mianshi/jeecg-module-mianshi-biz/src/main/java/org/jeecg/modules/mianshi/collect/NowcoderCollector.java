package org.jeecg.modules.mianshi.collect;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class NowcoderCollector implements QuestionCollector {

    @Override
    public String name() {
        return "nowcoder";
    }

    @Override
    public List<CollectRawItem> collect(CollectContext ctx) {
        List<String> keywords = CollectTextUtil.splitKeywords(ctx.getKeyword());
        if (keywords.isEmpty()) {
            keywords = List.of(ctx.getCategory().getName() + "面试");
        }
        List<CollectRawItem> items = new ArrayList<>();
        Map<String, String> seen = new LinkedHashMap<>();
        for (String keyword : keywords) {
            if (items.size() >= ctx.getLimit()) {
                break;
            }
            String query = CollectTextUtil.interviewSearchKeyword(keyword);
            for (int page = 1; page <= 2 && items.size() < ctx.getLimit(); page++) {
                for (Map.Entry<String, String> hit : search(ctx.getHttp(), query, page).entrySet()) {
                    if (seen.put(hit.getKey(), hit.getValue()) != null) {
                        continue;
                    }
                    if (!CollectTextUtil.isInterviewArticle(hit.getValue())) {
                        continue;
                    }
                    String html = fetchBody(ctx.getHttp(), hit.getKey());
                    if (StringUtils.isBlank(html)) {
                        continue;
                    }
                    List<CollectRawItem> extracted = CollectTextUtil.extractInterviewItems(
                            CollectTextUtil.htmlToMarkdown(html), name(), hit.getKey(), hit.getKey());
                    for (CollectRawItem item : extracted) {
                        if (!CollectTextUtil.containsKeyword(item, ctx.getKeyword())
                                && StringUtils.isNotBlank(ctx.getKeyword())) {
                            continue;
                        }
                        items.add(item);
                        if (items.size() >= ctx.getLimit()) {
                            return items;
                        }
                    }
                }
            }
        }
        ctx.note("牛客整理出 " + items.size() + " 题" + (items.isEmpty() ? "（搜索页多为前端渲染，常抓不到）" : ""));
        return items;
    }

    private Map<String, String> search(CollectHttp http, String keyword, int page) {
        String url = "https://www.nowcoder.com/search?query="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&type=all&page=" + page;
        String html = http.get(url);
        Map<String, String> results = new LinkedHashMap<>();
        if (StringUtils.isBlank(html)) {
            return results;
        }
        Document doc = Jsoup.parse(html, "https://www.nowcoder.com");
        for (Element a : doc.select("a[href]")) {
            String href = a.absUrl("href");
            String text = a.text().strip();
            if ((href.contains("/discuss/") || href.contains("/feed/main/detail/"))
                    && text.length() >= 8) {
                results.putIfAbsent(href.split("\\?")[0], text);
            }
            if (results.size() >= 20) {
                break;
            }
        }
        return results;
    }

    private String fetchBody(CollectHttp http, String url) {
        String html = http.get(url);
        if (StringUtils.isBlank(html)) {
            return "";
        }
        Document doc = Jsoup.parse(html);
        Element node = doc.selectFirst(".post-topic-main, .feed-content, article, .nc-post-content");
        return node == null ? "" : node.outerHtml();
    }
}
