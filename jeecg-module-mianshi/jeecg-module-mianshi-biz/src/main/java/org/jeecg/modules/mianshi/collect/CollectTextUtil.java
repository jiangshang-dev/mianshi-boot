package org.jeecg.modules.mianshi.collect;

import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 采集用的正文清洗和「本地拆题」。
 * <p>
 * 文档版式不统一，不能只靠一种正则。{@link #extractInterviewItems} 会同时试：
 * 单独成行的问句（面试鸭速记通关版）、编号题（1. 什么是集合）、问：/面试官：，
 * 再挑拆出合格题最多的那条。答案模板里的「问题：…回答：…」当举例丢掉。
 */
public final class CollectTextUtil {

    private static final Pattern SPACE_RE = Pattern.compile("[ \\t\\u00a0\\u3000]+");
    private static final Pattern MULTI_NL_RE = Pattern.compile("\\n{3,}");
    private static final Pattern HEADING_MARK_RE = Pattern.compile("^#{1,6}\\s*");
    private static final Pattern STAR_RE = Pattern.compile("[⭐★☆️*]+\\s*");
    private static final Pattern INDEX_RE = Pattern.compile("^\\s*(?:\\d+|[一二三四五六七八九十]+)[.、)\\]]\\s*");
    private static final Pattern PUNCT_RE = Pattern.compile("[\\s`~!@#$%^&*+=|{}\\[\\]:;'\"<>?,./\\\\\\-—_（）()【】《》]+");
    private static final Pattern AD_RE = Pattern.compile(
            "(关注公众号|微信扫码|加群学习|原文链接|版权声明|未经允许不得转载|点击上方|求职交流群)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern QUESTION_HINT_RE = Pattern.compile(
            "(？|\\?|什么|为何|为什么|如何|怎么|区别|原理|实现|说说|讲讲|了解|优缺点|场景|对比|简述|解释|常考|谈谈|理解|哪些|机制|有何|吗|么|特点|好处|作用|定义|底层|(?i)vs)");
    private static final Pattern TUTORIAL_NOISE_RE = Pattern.compile(
            "(入门|教程|官网|简介|保姆级|从零|手册|学习路线|环境搭建|安装指南|https?://|www\\.|笔记合集)");
    private static final Pattern INTERVIEW_ARTICLE_RE = Pattern.compile("(面试|面经|常考|笔试|高频题)");
    private static final Pattern H1_RE = Pattern.compile("(?m)^#\\s+(.+)$");
    private static final Pattern H3_RE = Pattern.compile("(?m)^###\\s+(.+)$");
    /** 「问：…」「面试官：…」单独成行。答案模板里的「问题：…回答：…」会另判成举例 */
    private static final Pattern QA_LINE_RE = Pattern.compile(
            "^(?:Q\\s*\\d*|问(?:题)?|面试官|一面|二面|三面|HR面)\\s*[：:.\\-、]\\s*(.+)$");
    /** 「1. 什么是集合」编号题，最多三位数，避免把年份行当成题 */
    private static final Pattern NUM_Q_RE = Pattern.compile("^\\s*(?:\\d{1,3})[.、)]\\s*(.+\\S)$");
    /** 同一行里的「问：…答：」 */
    private static final Pattern INLINE_QA_RE = Pattern.compile(
            "(?:\\d{1,3}[.、．)]\\s*)?(?:问(?:题)?\\s*[:：]\\s*)?([^\\n]{4,80}?[？?])\\s*(?:答案|答)\\s*[:：]\\s*");
    /** 答案里的分点「1）」不是新题 */
    private static final Pattern NESTED_NUM_RE = Pattern.compile("^\\s*\\d+[）).、．]");
    private static final Pattern ANSWER_LINE_RE = Pattern.compile("^(?:答|回答)\\s*[：:].*");
    /** 举例/模板前文，后面的「问题：」是示例不是原题 */
    private static final Pattern EXAMPLE_CUE_RE = Pattern.compile("例如|比如|譬如|示例|模板|如下|伪代码|举例");
    /** 独立问句行若以这些词开头，多半是答案里的反问，不是题干 */
    private static final Pattern NOT_TITLE_LEAD_RE = Pattern.compile(
            "^(?:例如|比如|譬如|所以|因此|于是|那么|但是|不过|其实|另外|此外|首先|其次|最后|总之|即|也就是|换句话说|如下)");
    private static final Pattern CODE_FENCE_RE = Pattern.compile("```[\\s\\S]*?```");
    private static final Pattern IMG_RE = Pattern.compile("!\\[.*?\\]\\(.*?\\)");

    private CollectTextUtil() {
    }

    public static String cleanTitle(String raw) {
        return cleanTitle(raw, 500);
    }

    public static String cleanTitle(String raw, int maxLen) {
        String text = unescape(raw);
        text = HEADING_MARK_RE.matcher(text).replaceFirst("");
        text = STAR_RE.matcher(text).replaceAll("");
        text = INDEX_RE.matcher(text).replaceFirst("");
        text = SPACE_RE.matcher(text).replaceAll(" ").trim();
        text = text.replaceAll("^[ \\t\\r\\n\\-—:：]+|[ \\t\\r\\n\\-—:：]+$", "");
        text = text.replaceAll("\\s+", " ");
        if (text.length() > maxLen) {
            text = text.substring(0, maxLen - 1).stripTrailing() + "…";
        }
        return text;
    }

    public static String normalizeTitleKey(String title) {
        String text = cleanTitle(title).toLowerCase(Locale.ROOT);
        text = text.replace("jdk1.8", "jdk8").replace("jdk 8", "jdk8");
        return PUNCT_RE.matcher(text).replaceAll("");
    }

    public static boolean isRedirectNoise(String text) {
        String t = StringUtils.defaultString(text);
        if (t.length() < 12) {
            return true;
        }
        String lower = t.toLowerCase(Locale.ROOT);
        return lower.contains("does not redirect automatically")
                || lower.contains("bing.com/ck/")
                || lower.contains("please [click here]")
                || (t.length() < 400 && lower.contains("click here") && lower.contains("http"));
    }

    /**
     * 像不像一道能拿去面试的题干。
     * 最短 4 字：合集里大量「什么是集合」只有 5 字，旧阈值 6 会整批丢掉。
     */
    public static boolean looksLikeQuestion(String title) {
        String t = cleanTitle(title).replaceFirst("^面试官[：:]\\s*", "");
        if (t.length() < 4 || t.length() > 120) {
            return false;
        }
        // 答案里的「1. 容量自增长；」也会撞上编号正则，句号/分号结尾的不当题干
        if (t.endsWith("；") || t.endsWith("。") || t.endsWith(";")) {
            return false;
        }
        boolean endsQuestion = t.endsWith("？") || t.endsWith("?");
        // 以问号结尾的长题干允许有逗号；没有问号的长逗号句更像答案片段
        if (!endsQuestion && t.length() > 40 && (t.contains("，") || t.contains(","))) {
            return false;
        }
        if (TUTORIAL_NOISE_RE.matcher(t).find()) {
            return false;
        }
        return QUESTION_HINT_RE.matcher(t).find() || endsQuestion;
    }

    /**
     * 答案里的举例问答，不能当成独立面试题。
     * 只看题干，以及正文开头那一小段是不是模板；长答案里夹着「问题：/【doc1】」举例不要紧。
     */
    public static boolean looksLikeEmbeddedExample(String title, String content) {
        String t = cleanTitle(title);
        if (t.isEmpty()) {
            return false;
        }
        if (t.contains("【doc") || t.contains("问题：") || t.contains("问题:")) {
            return true;
        }
        String lead = StringUtils.defaultString(content).strip();
        if (lead.isEmpty()) {
            return false;
        }
        int cut = lead.indexOf('\n');
        String firstLine = cut < 0 ? lead : lead.substring(0, cut);
        // 正文第一行就是引用块/短模板，说明这道「题」本身是举例
        if (firstLine.contains("【doc") || firstLine.contains("doc1】")) {
            return true;
        }
        boolean answerLead = firstLine.startsWith("回答") || firstLine.startsWith("答：") || firstLine.startsWith("答:");
        return answerLead && firstLine.length() < 220 && (firstLine.contains("【") || firstLine.contains("doc"));
    }

    public static boolean isUsableTitle(String title) {
        String t = cleanTitle(title).replaceFirst("^面试官[：:]\\s*", "");
        return t.length() >= 6 && t.length() <= 120 && !TUTORIAL_NOISE_RE.matcher(t).find();
    }

    public static boolean isInterviewArticle(String title) {
        String t = StringUtils.defaultString(title);
        if (TUTORIAL_NOISE_RE.matcher(t).find() && !INTERVIEW_ARTICLE_RE.matcher(t).find()) {
            return false;
        }
        return INTERVIEW_ARTICLE_RE.matcher(t).find() || looksLikeQuestion(t);
    }

    public static String interviewSearchKeyword(String keyword) {
        String key = StringUtils.trimToEmpty(keyword);
        if (key.isEmpty()) {
            return "面试题";
        }
        if (INTERVIEW_ARTICLE_RE.matcher(key).find()) {
            return key;
        }
        return key + "面试题";
    }

    public static String htmlToMarkdown(String raw) {
        if (StringUtils.isBlank(raw)) {
            return "";
        }
        if (!raw.contains("<")) {
            return cleanMarkdown(raw);
        }
        Document doc = Jsoup.parse(raw);
        doc.select("script, style, noscript, iframe").remove();
        for (int level = 1; level <= 4; level++) {
            String hashes = "#".repeat(Math.max(2, level));
            for (Element heading : doc.select("h" + level)) {
                heading.replaceWith(new Element("p").text(hashes + " " + heading.text()));
            }
        }
        for (Element ol : doc.select("ol")) {
            int index = 1;
            for (Element li : ol.select("> li")) {
                li.prependText(index++ + ". ");
            }
        }
        for (Element pre : doc.select("pre")) {
            pre.replaceWith(new Element("p").text("```\n" + pre.text() + "\n```"));
        }
        for (Element img : doc.select("img")) {
            String alt = StringUtils.defaultIfBlank(img.attr("alt"), "图片");
            String src = img.attr("src");
            img.replaceWith(new Element("p").text(StringUtils.isNotBlank(src) ? "![" + alt + "](" + src + ")" : alt));
        }
        for (Element a : doc.select("a")) {
            String href = a.attr("href");
            String label = StringUtils.defaultIfBlank(a.text(), href);
            a.replaceWith(new Element("p").text(StringUtils.isNotBlank(href) ? "[" + label + "](" + href + ")" : label));
        }
        String html = (doc.body() == null ? doc : doc.body()).html()
                .replaceAll("(?i)<br[^>]*>", "[[NL]]")
                .replaceAll("(?i)</(p|div|h[1-6]|li|tr|blockquote|pre|section|article)>", "[[NL]]");
        return cleanMarkdown(Jsoup.parse(html).text().replace("[[NL]]", "\n"));
    }

    public static String cleanMarkdown(String raw) {
        return cleanMarkdown(raw, 180000);
    }

    public static String cleanMarkdown(String raw, int maxChars) {
        String text = unescape(raw).replace("\r\n", "\n").replace("\r", "\n");
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            String stripped = rstrip(line);
            if (AD_RE.matcher(stripped).find() && stripped.length() < 80) {
                continue;
            }
            lines.add(stripped);
        }
        text = MULTI_NL_RE.matcher(String.join("\n", lines)).replaceAll("\n\n").strip();
        if (text.length() > maxChars) {
            text = text.substring(0, maxChars - 20).stripTrailing() + "\n\n…（已截断）";
        }
        return text;
    }

    public static String spokenAnswer(String content) {
        String body = StringUtils.defaultString(content);
        body = CODE_FENCE_RE.matcher(body).replaceAll(" ");
        body = IMG_RE.matcher(body).replaceAll(" ");
        List<String> picked = new ArrayList<>();
        int total = 0;
        for (String part : body.split("\\n{2,}")) {
            String p = part.strip();
            if (p.isEmpty() || p.startsWith("#") || p.startsWith("-") || p.startsWith("*") || p.startsWith("|")) {
                continue;
            }
            String compact = SPACE_RE.matcher(p).replaceAll(" ");
            if (compact.length() < 12) {
                continue;
            }
            picked.add(compact);
            total += compact.length();
            if (total >= 360) {
                break;
            }
        }
        String text = String.join(" ", picked).strip();
        if (text.isEmpty()) {
            text = "面试时先给结论，再结合原理、对比和项目落地展开。";
        }
        if (text.length() > 360) {
            text = text.substring(0, 359).stripTrailing() + "…";
        }
        return text;
    }

    public static String mapDifficulty(String raw, String title, boolean hot) {
        String text = (StringUtils.defaultString(raw) + " " + StringUtils.defaultString(title)).toLowerCase(Locale.ROOT);
        if (hot || text.contains("高频") || text.contains("hot") || text.contains("常考") || text.contains("⭐")) {
            return "高频";
        }
        if (text.contains("简单") || text.contains("easy") || text.contains("初级") || text.contains("入门")) {
            return "初级";
        }
        if (text.contains("困难") || text.contains("hard") || text.contains("高级") || text.contains("大厂")) {
            return "高级";
        }
        if (text.contains("中等") || text.contains("medium") || text.contains("中级")) {
            return "中级";
        }
        return "中级";
    }

    public static List<CollectRawItem> splitMarkdownQuestions(String md, String source, String sourceKeyPrefix, String sourceUrl) {
        String text = StringUtils.defaultString(md).replace("\r\n", "\n");
        Matcher matcher = H3_RE.matcher(text);
        List<int[]> spans = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        while (matcher.find()) {
            spans.add(new int[]{matcher.start(), matcher.end()});
            titles.add(matcher.group(1));
        }
        List<CollectRawItem> items = new ArrayList<>();
        for (int i = 0; i < spans.size(); i++) {
            String title = cleanTitle(titles.get(i));
            if (!looksLikeQuestion(title)) {
                continue;
            }
            int start = spans.get(i)[1];
            int end = i + 1 < spans.size() ? spans.get(i + 1)[0] : text.length();
            String body = cleanMarkdown(text.substring(start, end));
            if (body.length() < 40) {
                continue;
            }
            CollectRawItem item = new CollectRawItem();
            item.setSource(source);
            item.setSourceKey(sourceKeyPrefix + "#" + i + ":" + title.substring(0, Math.min(80, title.length())));
            item.setTitle(title);
            item.setContent(body);
            item.setSourceUrl(sourceUrl);
            item.setHot(title.contains("高频") || title.contains("常考"));
            items.add(item);
        }
        return items;
    }

    public static List<CollectRawItem> splitMianjing(String text, String source, String sourceKey, String sourceUrl) {
        return splitMianjing(text, source, sourceKey, sourceUrl, 12);
    }

    /**
     * 从 PDF/Markdown 正文拆出原题。版式不统一，按「哪种结构合格题更多」选路。
     * <ul>
     *   <li>面试鸭速记：单独成行、以问号结尾（什么是 Advanced RAG？）</li>
     *   <li>合集编号：1. 什么是集合</li>
     *   <li>问答体：问： / 面试官：；答案模板里的「问题：…回答：…」会丢掉</li>
     * </ul>
     */
    public static List<CollectRawItem> extractInterviewItems(String text, String source, String sourceKey, String sourceUrl) {
        return extractInterviewItems(text, source, sourceKey, sourceUrl, 12);
    }

    public static List<CollectRawItem> extractInterviewItems(String text, String source, String sourceKey, String sourceUrl,
                                                            int maxItems) {
        int cap = Math.max(1, maxItems);
        String body = cleanMarkdown(text);
        String[] lines = mergeWrappedLines(body);
        List<CollectRawItem> markdown = splitMarkdownQuestions(text, source, sourceKey, sourceUrl);
        List<CollectRawItem> standalone = splitStandaloneQuestionLines(lines, source, sourceKey, sourceUrl, cap);
        List<CollectRawItem> numbered = pairsToItems(extractQa(lines, NUM_Q_RE), source, sourceKey, sourceUrl, cap);
        List<CollectRawItem> asked = pairsToItems(extractQa(lines, QA_LINE_RE), source, sourceKey, sourceUrl, cap);
        List<CollectRawItem> items = pickRichest(standalone, numbered, asked, markdown);
        if (usableCount(items) == 0) {
            items = extractInlineQa(String.join("\n", lines), source, sourceKey, sourceUrl, cap);
        }
        List<CollectRawItem> questions = new ArrayList<>();
        for (CollectRawItem item : items) {
            if (!looksLikeQuestion(item.getTitle()) || StringUtils.length(item.getContent()) < 20) {
                continue;
            }
            if (looksLikeEmbeddedExample(item.getTitle(), item.getContent())) {
                continue;
            }
            questions.add(item);
            if (questions.size() >= cap) {
                break;
            }
        }
        return questions;
    }

    public static List<CollectRawItem> splitMianjing(String text, String source, String sourceKey, String sourceUrl,
                                                    int maxItems) {
        String[] lines = mergeWrappedLines(cleanMarkdown(text));
        List<CollectRawItem> asked = pairsToItems(extractQa(lines, QA_LINE_RE), source, sourceKey, sourceUrl, maxItems);
        List<CollectRawItem> numbered = pairsToItems(extractQa(lines, NUM_Q_RE), source, sourceKey, sourceUrl, maxItems);
        List<CollectRawItem> items = usableCount(numbered) >= usableCount(asked) ? numbered : asked;
        if (usableCount(items) == 0) {
            return extractInlineQa(String.join("\n", lines), source, sourceKey, sourceUrl, maxItems);
        }
        return items;
    }

    /** 哪种版式拆出的合格题更多，就用哪条；避免一份 PDF 里一个「问题：」举例盖掉几十道真题。 */
    private static List<CollectRawItem> pickRichest(List<CollectRawItem> standalone,
                                                    List<CollectRawItem> numbered,
                                                    List<CollectRawItem> asked,
                                                    List<CollectRawItem> markdown) {
        List<CollectRawItem> best = markdown;
        if (usableCount(asked) > usableCount(best)) {
            best = asked;
        }
        if (usableCount(numbered) > usableCount(best)) {
            best = numbered;
        }
        if (usableCount(standalone) > usableCount(best)) {
            best = standalone;
        }
        return best;
    }

    private static int usableCount(List<CollectRawItem> items) {
        int n = 0;
        if (items == null) {
            return 0;
        }
        for (CollectRawItem item : items) {
            if (looksLikeQuestion(item.getTitle())
                    && StringUtils.length(item.getContent()) >= 20
                    && !looksLikeEmbeddedExample(item.getTitle(), item.getContent())) {
                n++;
            }
        }
        return n;
    }

    /** 一个 Markdown 文件就是一道题（开源题库常见写法）。 */
    public static CollectRawItem extractSingleQuestionFile(String md, String source, String sourceKey, String sourceUrl) {
        return extractSingleQuestionFile(md, source, sourceKey, sourceUrl, true);
    }

    public static CollectRawItem extractSingleQuestionFile(String md, String source, String sourceKey, String sourceUrl,
                                                           boolean requireQuestionHint) {
        String text = StringUtils.defaultString(md);
        Matcher matcher = H1_RE.matcher(text);
        String title = "";
        String body = text;
        if (matcher.find()) {
            title = cleanTitle(matcher.group(1).replaceFirst("^面试官[：:]\\s*", ""));
            body = cleanMarkdown(text.substring(matcher.end()));
        } else {
            title = cleanTitle(text.split("\n", 2)[0]);
            body = cleanMarkdown(text);
        }
        boolean titleOk = requireQuestionHint ? looksLikeQuestion(title) : isUsableTitle(title);
        if (!titleOk || body.length() < 40) {
            return null;
        }
        CollectRawItem item = new CollectRawItem();
        item.setSource(source);
        item.setSourceKey(sourceKey);
        item.setTitle(title);
        item.setContent(body);
        item.setSourceUrl(sourceUrl);
        item.setHot(title.contains("高频") || title.contains("常考"));
        return item;
    }

    private static List<CollectRawItem> extractInlineQa(String body, String source, String sourceKey, String sourceUrl,
                                                       int maxItems) {
        Matcher matcher = INLINE_QA_RE.matcher(body);
        List<int[]> spans = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        while (matcher.find()) {
            String title = cleanTitle(matcher.group(1));
            if (!looksLikeQuestion(title) || looksLikeEmbeddedExample(title, "")) {
                continue;
            }
            spans.add(new int[]{matcher.start(), matcher.end()});
            titles.add(title);
        }
        List<CollectRawItem> items = new ArrayList<>();
        int cap = Math.max(1, maxItems);
        for (int i = 0; i < spans.size(); i++) {
            int start = spans.get(i)[1];
            int end = i + 1 < spans.size() ? spans.get(i + 1)[0] : body.length();
            String content = cleanMarkdown(body.substring(start, end));
            if (content.length() < 20) {
                continue;
            }
            CollectRawItem item = new CollectRawItem();
            item.setSource(source);
            item.setSourceKey(sourceKey + "#i" + i);
            item.setTitle(titles.get(i));
            item.setContent(content);
            item.setSourceUrl(sourceUrl);
            items.add(item);
            if (items.size() >= cap) {
                break;
            }
        }
        return items;
    }

    public static List<String> splitKeywords(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String part : keyword.trim().split("[,，、;；\\s]+")) {
            String token = part.trim();
            if (token.length() >= 2 && !out.contains(token)) {
                out.add(token);
            }
        }
        return out;
    }

    public static boolean containsKeyword(CollectRawItem item, String keyword) {
        List<String> keys = splitKeywords(keyword);
        if (keys.isEmpty()) {
            return true;
        }
        String blob = (StringUtils.defaultString(item.getTitle()) + "\n" + StringUtils.defaultString(item.getContent()))
                .toLowerCase(Locale.ROOT);
        for (String key : keys) {
            if (blob.contains(key.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public static String dumpsJsonList(List<String> values, int maxChars) {
        Set<String> uniq = new LinkedHashSet<>();
        if (values != null) {
            for (String value : values) {
                if (StringUtils.isNotBlank(value)) {
                    uniq.add(value.trim());
                }
            }
        }
        String json = com.alibaba.fastjson.JSON.toJSONString(uniq);
        while (json.length() > maxChars && !uniq.isEmpty()) {
            String last = null;
            for (String item : uniq) {
                last = item;
            }
            uniq.remove(last);
            json = com.alibaba.fastjson.JSON.toJSONString(uniq);
        }
        return json;
    }

    public static FrontMatter parseFrontMatter(String raw) {
        FrontMatter fm = new FrontMatter();
        if (raw == null) {
            fm.body = "";
            return fm;
        }
        String text = raw.replace("\r\n", "\n");
        if (!text.startsWith("---")) {
            fm.body = text;
            return fm;
        }
        int end = text.indexOf("\n---", 3);
        if (end < 0) {
            fm.body = text;
            return fm;
        }
        String header = text.substring(3, end);
        fm.body = text.substring(end + 4).replaceFirst("^\\n", "");
        for (String line : header.split("\n")) {
            int idx = line.indexOf(':');
            if (idx <= 0) {
                continue;
            }
            String key = line.substring(0, idx).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(idx + 1).trim().replaceAll("^['\"]|['\"]$", "");
            if ("title".equals(key)) {
                fm.title = value;
            } else if ("category".equals(key)) {
                fm.category = value;
            } else if ("tag".equals(key) || "tags".equals(key)) {
                fm.tags.addAll(List.of(value.replace("[", "").replace("]", "").split("[,，]")));
            }
        }
        return fm;
    }

    /** 按行扫题干，下一题出现前的正文都算当前题答案。答案里的模板举例不新开题。 */
    private static List<String[]> extractQa(String[] lines, Pattern pattern) {
        List<String[]> found = new ArrayList<>();
        String current = "";
        List<String> buf = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String stripped = lines[i].strip();
            Matcher m = pattern.matcher(stripped);
            if (m.matches() && looksLikeQuestion(m.group(1))) {
                if (isEmbeddedExampleLine(lines, i, m.group(1), StringUtils.isNotBlank(current))) {
                    if (StringUtils.isNotBlank(current)) {
                        buf.add(lines[i]);
                    }
                    continue;
                }
                if (StringUtils.isNotBlank(current) && !buf.isEmpty()) {
                    found.add(new String[]{current, String.join("\n", buf).strip()});
                }
                current = cleanTitle(m.group(1));
                buf = new ArrayList<>();
            } else if (StringUtils.isNotBlank(current)) {
                buf.add(lines[i]);
            }
        }
        if (StringUtils.isNotBlank(current) && !buf.isEmpty()) {
            found.add(new String[]{current, String.join("\n", buf).strip()});
        }
        return found;
    }

    /**
     * 面试鸭速记通关版：真题单独成行并以问号结尾。
     * PDF 抽字可能把「【doc2】…问题：GDP…？」粘在一行，这类直接丢掉。
     */
    private static List<CollectRawItem> splitStandaloneQuestionLines(String[] lines, String source, String sourceKey,
                                                                    String sourceUrl, int maxItems) {
        List<int[]> hits = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String title = standaloneTitle(lines[i]);
            if (title == null) {
                continue;
            }
            hits.add(new int[]{i});
            titles.add(title);
        }
        List<CollectRawItem> items = new ArrayList<>();
        int cap = Math.max(1, maxItems);
        for (int i = 0; i < hits.size(); i++) {
            int from = hits.get(i)[0] + 1;
            int to = i + 1 < hits.size() ? hits.get(i + 1)[0] : lines.length;
            String content = String.join("\n", Arrays.copyOfRange(lines, from, to)).strip();
            if (content.length() < 20) {
                continue;
            }
            CollectRawItem item = new CollectRawItem();
            item.setSource(source);
            item.setSourceKey(sourceKey + "#s" + i);
            item.setTitle(titles.get(i));
            item.setContent(cleanMarkdown(content));
            item.setSourceUrl(sourceUrl);
            item.setHot(titles.get(i).contains("高频") || titles.get(i).contains("常考"));
            items.add(item);
            if (items.size() >= cap) {
                break;
            }
        }
        return items;
    }

    private static String standaloneTitle(String raw) {
        String s = StringUtils.defaultString(raw).strip();
        if (s.length() < 8 || s.length() > 120) {
            return null;
        }
        if (!(s.endsWith("？") || s.endsWith("?"))) {
            return null;
        }
        if (NESTED_NUM_RE.matcher(s).find() || ANSWER_LINE_RE.matcher(s).matches()) {
            return null;
        }
        if (s.contains("【doc") || s.contains("问题：") || s.contains("问题:") || s.contains("回答：") || s.contains("回答:")) {
            return null;
        }
        if (NOT_TITLE_LEAD_RE.matcher(s).find()) {
            return null;
        }
        String title = cleanTitle(s);
        return looksLikeQuestion(title) ? title : null;
    }

    private static List<CollectRawItem> pairsToItems(List<String[]> pairs, String source, String sourceKey,
                                                    String sourceUrl, int maxItems) {
        List<CollectRawItem> items = new ArrayList<>();
        int cap = Math.max(1, maxItems);
        int i = 0;
        for (String[] pair : pairs) {
            if (pair[1].length() < 20) {
                continue;
            }
            CollectRawItem item = new CollectRawItem();
            item.setSource(source);
            item.setSourceKey(sourceKey + "#q" + i++);
            item.setTitle(pair[0]);
            item.setContent(pair[1]);
            item.setSourceUrl(sourceUrl);
            items.add(item);
            if (items.size() >= cap) {
                break;
            }
        }
        return items;
    }

    /**
     * PDF 题干常在行尾被切断：「…使用基础模」下一行只有「型？」。拼回去再认。
     */
    private static String[] mergeWrappedLines(String body) {
        String[] raw = StringUtils.defaultString(body).split("\n", -1);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < raw.length; i++) {
            String s = raw[i].strip();
            if (i + 1 < raw.length) {
                String nxt = raw[i + 1].strip();
                if (!s.isEmpty() && !nxt.isEmpty() && !endsSentence(s)
                        && (nxt.endsWith("？") || nxt.endsWith("?")) && nxt.length() <= 24) {
                    s = s + nxt;
                    i++;
                }
            }
            out.add(s);
        }
        return out.toArray(new String[0]);
    }

    private static boolean endsSentence(String s) {
        if (s.isEmpty()) {
            return false;
        }
        char c = s.charAt(s.length() - 1);
        return c == '。' || c == '！' || c == '？' || c == '；' || c == '?' || c == '!';
    }

    /** 「问题：」后紧跟「回答：」，且前文是举例/角色模板，则留在当前答案里。 */
    private static boolean isEmbeddedExampleLine(String[] lines, int i, String title, boolean alreadyInQuestion) {
        String stripped = lines[i].strip();
        boolean wentiPrefix = stripped.startsWith("问题");
        String next = nextNonEmpty(lines, i + 1);
        boolean nextIsAnswer = ANSWER_LINE_RE.matcher(next).matches();
        String prev = joinRange(lines, Math.max(0, i - 6), i);
        boolean cue = EXAMPLE_CUE_RE.matcher(prev).find();
        boolean roleTpl = prev.contains("你是一个") || prev.contains("你是一名") || prev.contains("根据以下材料")
                || prev.contains("请根据以下");
        String following = joinRange(lines, i, Math.min(lines.length, i + 4));
        boolean docCite = following.contains("【doc") || following.contains("doc1");
        if (wentiPrefix && (roleTpl || (cue && nextIsAnswer) || docCite)) {
            return true;
        }
        if (alreadyInQuestion && nextIsAnswer && (cue || roleTpl || docCite)) {
            return true;
        }
        return wentiPrefix && looksLikeEmbeddedExample(title, next);
    }

    private static String nextNonEmpty(String[] lines, int from) {
        for (int i = from; i < lines.length; i++) {
            if (StringUtils.isNotBlank(lines[i])) {
                return lines[i].strip();
            }
        }
        return "";
    }

    private static String joinRange(String[] lines, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to && i < lines.length; i++) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(lines[i]);
        }
        return sb.toString();
    }

    private static String unescape(String raw) {
        if (raw == null) {
            return "";
        }
        return org.jsoup.parser.Parser.unescapeEntities(raw, true);
    }

    private static String rstrip(String line) {
        int i = line.length();
        while (i > 0 && (line.charAt(i - 1) == ' ' || line.charAt(i - 1) == '\t')) {
            i--;
        }
        return line.substring(0, i);
    }

    public static class FrontMatter {
        public String title = "";
        public String category = "";
        public List<String> tags = new ArrayList<>();
        public String body = "";
    }
}
