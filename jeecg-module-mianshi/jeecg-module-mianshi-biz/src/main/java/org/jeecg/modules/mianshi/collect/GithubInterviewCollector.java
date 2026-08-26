package org.jeecg.modules.mianshi.collect;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 从已经整理成问答的开源面试仓库采集，而不是从博客站硬拆。
 */
@Slf4j
public class GithubInterviewCollector implements QuestionCollector {

    private static final Map<String, String> GITHUB_HEADERS = Map.of(
            "Accept", "application/vnd.github+json",
            "X-GitHub-Api-Version", "2022-11-28"
    );

    private static final List<SourceSpec> SOURCES = List.of(
            new SourceSpec("febobo", "web-interview", "master", "one-file", List.of(
                    new PathSpec("docs/vue", true, "vue,前端,javascript"),
                    new PathSpec("docs/vue3", true, "vue,vue3,前端"),
                    new PathSpec("docs/React", true, "react,前端,javascript"),
                    new PathSpec("docs/JavaScript", true, "javascript,js,前端,es"),
                    new PathSpec("docs/es6", true, "es6,javascript,js,前端"),
                    new PathSpec("docs/css", true, "css,前端"),
                    new PathSpec("docs/http", true, "http,网络,前端,浏览器"),
                    new PathSpec("docs/webpack", true, "webpack,工程化,前端"),
                    new PathSpec("docs/typescript", true, "typescript,ts,前端"),
                    new PathSpec("docs/NodeJS", true, "node,nodejs,前端"),
                    new PathSpec("docs/algorithm", true, "算法,leetcode"),
                    new PathSpec("docs/applet", true, "小程序,前端"),
                    new PathSpec("docs/design", true, "设计模式"),
                    new PathSpec("docs/git", true, "git"),
                    new PathSpec("docs/linux", true, "linux,操作系统")
            )),
            new SourceSpec("Snailclimb", "JavaGuide-Interview", "master", "split", List.of(
                    new PathSpec("docs/java/java-basis.md", false, "java,基础,jvm,jdk,jre"),
                    new PathSpec("docs/java/java-collection.md", false, "java,集合,hashmap,list,set,map"),
                    new PathSpec("docs/java/java-concurrent.md", false, "java,并发,线程,锁"),
                    new PathSpec("docs/java/java-jvm.md", false, "java,jvm,垃圾回收,gc"),
                    new PathSpec("docs/database/mysql.md", false, "mysql,数据库,sql,索引"),
                    new PathSpec("docs/database/redis.md", false, "redis,缓存"),
                    new PathSpec("docs/system-design/spring.md", false, "spring,springboot,后端,java"),
                    new PathSpec("docs/system-design/design-pattern.md", false, "设计模式"),
                    new PathSpec("docs/cs-basics/network.md", false, "网络,http,tcp"),
                    new PathSpec("docs/cs-basics/operating-system.md", false, "操作系统,linux"),
                    new PathSpec("docs/cs-basics/data-structure.md", false, "数据结构,算法"),
                    new PathSpec("docs/cs-basics/algorithms.md", false, "算法"),
                    new PathSpec("docs/distributed-system/distributed-system.md", false, "分布式,微服务")
            ))
    );

    @Override
    public String name() {
        return "github";
    }

    @Override
    public List<CollectRawItem> collect(CollectContext ctx) {
        List<CollectRawItem> items = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        int files = 0;
        for (SourceSpec source : SOURCES) {
            if (items.size() >= ctx.getLimit()) {
                break;
            }
            for (PathSpec spec : matchPaths(source, ctx)) {
                if (items.size() >= ctx.getLimit()) {
                    break;
                }
                for (String path : listMarkdown(ctx.getHttp(), source, spec)) {
                    if (items.size() >= ctx.getLimit()) {
                        break;
                    }
                    if (!seen.add(source.owner + "/" + path)) {
                        continue;
                    }
                    String md = fetchMarkdown(ctx.getHttp(), source, path);
                    if (StringUtils.length(md) < 80) {
                        continue;
                    }
                    files++;
                    String pageUrl = "https://github.com/" + source.owner + "/" + source.repo
                            + "/blob/" + source.ref + "/" + path;
                    List<CollectRawItem> extracted;
                    if ("one-file".equals(source.mode)) {
                        CollectRawItem one = CollectTextUtil.extractSingleQuestionFile(md, name(), path, pageUrl);
                        extracted = one == null ? List.of() : List.of(one);
                    } else {
                        extracted = CollectTextUtil.splitMarkdownQuestions(md, name(), path, pageUrl);
                    }
                    for (CollectRawItem item : extracted) {
                        item.getTags().add("开源题库");
                        if (StringUtils.isNotBlank(ctx.getKeyword())
                                && !CollectTextUtil.containsKeyword(item, ctx.getKeyword())) {
                            continue;
                        }
                        items.add(item);
                        if (items.size() >= ctx.getLimit()) {
                            break;
                        }
                    }
                }
            }
        }
        ctx.note("开源题库读取 " + files + " 个文件，拆出 " + items.size() + " 题");
        if (items.isEmpty()) {
            ctx.note("没有匹配到题，可换关键词，例如 Vue、HashMap、Redis、JVM");
        }
        return items;
    }

    private List<PathSpec> matchPaths(SourceSpec source, CollectContext ctx) {
        List<String> keys = CollectTextUtil.splitKeywords(ctx.getKeyword());
        List<PathSpec> matched = new ArrayList<>();
        if (!keys.isEmpty()) {
            for (PathSpec spec : source.paths) {
                if (hit(spec, keys)) {
                    matched.add(spec);
                }
            }
            if (!matched.isEmpty()) {
                return matched;
            }
        }
        String category = StringUtils.defaultString(ctx.getCategory() == null ? null : ctx.getCategory().getName());
        if (StringUtils.isNotBlank(category)) {
            for (PathSpec spec : source.paths) {
                if (hit(spec, List.of(category))) {
                    matched.add(spec);
                }
            }
        }
        return matched;
    }

    private boolean hit(PathSpec spec, List<String> tokens) {
        String blob = (spec.path + "," + spec.tags).toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            if (blob.contains(token.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private List<String> listMarkdown(CollectHttp http, SourceSpec source, PathSpec spec) {
        if (!spec.directory) {
            return List.of(spec.path);
        }
        String url = "https://api.github.com/repos/" + source.owner + "/" + source.repo
                + "/contents/" + encodePath(spec.path) + "?ref=" + source.ref;
        String body = http.get(url, GITHUB_HEADERS);
        List<String> files = parseGithubContents(body, spec.path);
        if (!files.isEmpty()) {
            return files;
        }
        return listMarkdownFromJsdelivr(http, source, spec);
    }

    private List<String> parseGithubContents(String body, String dir) {
        List<String> files = new ArrayList<>();
        if (StringUtils.isBlank(body) || body.charAt(0) != '[') {
            log.warn("GitHub 目录读取失败 {}", dir);
            return files;
        }
        try {
            JSONArray rows = JSON.parseArray(body);
            for (int i = 0; i < rows.size(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (!"file".equals(row.getString("type"))) {
                    continue;
                }
                String path = row.getString("path");
                if (path != null && path.endsWith(".md") && !path.toLowerCase(Locale.ROOT).endsWith("readme.md")) {
                    files.add(path);
                }
            }
        } catch (Exception e) {
            log.warn("解析 GitHub 目录失败: {}", e.getMessage());
        }
        return files;
    }

    private List<String> listMarkdownFromJsdelivr(CollectHttp http, SourceSpec source, PathSpec spec) {
        String url = "https://data.jsdelivr.com/v1/packages/gh/" + source.owner + "/" + source.repo
                + "@" + source.ref + "/flat";
        String body = http.get(url, Map.of("Accept", "application/json"));
        List<String> files = new ArrayList<>();
        if (StringUtils.isBlank(body) || body.charAt(0) != '{') {
            return files;
        }
        try {
            JSONArray rows = JSON.parseObject(body).getJSONArray("files");
            if (rows == null) {
                return files;
            }
            String prefix = "/" + spec.path + "/";
            for (int i = 0; i < rows.size(); i++) {
                String path = StringUtils.defaultString(rows.getJSONObject(i).getString("name"));
                if (path.startsWith(prefix) && path.endsWith(".md") && !path.toLowerCase(Locale.ROOT).endsWith("readme.md")) {
                    files.add(path.substring(1));
                }
            }
        } catch (Exception e) {
            log.warn("解析 jsDelivr 目录失败: {}", e.getMessage());
        }
        return files;
    }

    private String fetchMarkdown(CollectHttp http, SourceSpec source, String path) {
        List<String> urls = List.of(
                "https://cdn.jsdelivr.net/gh/" + source.owner + "/" + source.repo + "@" + source.ref + "/" + path,
                "https://raw.githubusercontent.com/" + source.owner + "/" + source.repo + "/" + source.ref + "/" + path
        );
        for (String url : urls) {
            String md = http.get(url);
            if (StringUtils.length(md) >= 80 && !md.startsWith("404")) {
                return md;
            }
        }
        return "";
    }

    private String encodePath(String path) {
        String[] parts = path.split("/");
        List<String> encoded = new ArrayList<>();
        for (String part : parts) {
            encoded.add(URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return String.join("/", encoded);
    }

    private record SourceSpec(String owner, String repo, String ref, String mode, List<PathSpec> paths) {
    }

    private record PathSpec(String path, boolean directory, String tags) {
    }
}
