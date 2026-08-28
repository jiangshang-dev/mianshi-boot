//package org.jeecg.modules.mianshi.collect;
//
//import lombok.extern.slf4j.Slf4j;
//import org.apache.commons.lang3.StringUtils;
//import org.jsoup.Jsoup;
//import org.jsoup.nodes.Document;
//import org.jsoup.nodes.Element;
//import org.jsoup.parser.Parser;
//
//import java.net.URI;
//import java.net.URLDecoder;
//import java.net.URLEncoder;
//import java.nio.charset.StandardCharsets;
//import java.util.ArrayList;
//import java.util.Base64;
//import java.util.LinkedHashSet;
//import java.util.List;
//import java.util.Locale;
//import java.util.Set;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//
///** 用搜索引擎按分类/关键词找网页，解开跳转链后再抓正文。 */
//@Slf4j
//public class WebSearchFetcher {
//
//    private static final Pattern DDG_UDDG = Pattern.compile("[?&]uddg=([^&]+)");
//    private static final Pattern META_REFRESH = Pattern.compile("url\\s*=\\s*['\"]?([^'\"\\s>]+)", Pattern.CASE_INSENSITIVE);
//    private static final Pattern HOST_RE = Pattern.compile("(?i)(?:https?://)?([a-z0-9.-]+\\.[a-z]{2,}(?:/\\S*)?)");
//    private static final Set<String> BLOCK = Set.of(
//            "taobao.com", "tmall.com", "jd.com", "pinduoduo.com", "weixin.qq.com",
//            "douyin.com", "tiktok.com", "bilibili.com", "youtube.com"
//    );
//    private static final Set<String> SEARCH_HOST = Set.of(
//            "bing.com", "cn.bing.com", "duckduckgo.com", "google.com", "google.com.hk",
//            "baidu.com", "microsoft.com", "msn.com"
//    );
//
//    private final CollectHttp http;
//
//    public WebSearchFetcher(CollectHttp http) {
//        this.http = http;
//    }
//
//    public List<String> search(String query, int limit) {
//        LinkedHashSet<String> urls = new LinkedHashSet<>();
//        urls.addAll(searchBingRss(query, limit));
//        if (urls.size() < limit) {
//            urls.addAll(searchBingHtml(query, limit));
//        }
//        if (urls.size() < limit) {
//            urls.addAll(searchDuckDuckGo(query, limit));
//        }
//        List<String> out = new ArrayList<>();
//        for (String url : urls) {
//            if (out.size() >= limit) {
//                break;
//            }
//            out.add(url);
//        }
//        return out;
//    }
//
//    public String fetchText(String url) {
//        String html = http.get(url);
//        String hop = extractRedirectTarget(html, url);
//        if (StringUtils.isNotBlank(hop) && !sameUrl(hop, url)) {
//            log.info("采集跟跳转 {} -> {}", abbreviate(url), abbreviate(hop));
//            html = http.get(hop);
//            url = hop;
//        }
//        if (looksLikeInterstitial(html) || StringUtils.length(html) < 200) {
//            return "";
//        }
//        Document doc = Jsoup.parse(html, url);
//        doc.select("script, style, noscript, iframe, nav, footer, aside, form, svg").remove();
//        String md = CollectTextUtil.htmlToMarkdown(doc.body() == null ? html : doc.body().html());
//        if (CollectTextUtil.isRedirectNoise(md)) {
//            return "";
//        }
//        if (md.length() > 12000) {
//            md = md.substring(0, 12000);
//        }
//        return md;
//    }
//
//    private List<String> searchBingRss(String query, int limit) {
//        String url = "https://www.bing.com/search?format=rss&q=" + encode(query);
//        String xml = http.get(url);
//        List<String> out = new ArrayList<>();
//        if (StringUtils.isBlank(xml) || !xml.contains("<item")) {
//            return out;
//        }
//        Document doc = Jsoup.parse(xml, url, Parser.xmlParser());
//        for (Element item : doc.select("item")) {
//            Element link = item.selectFirst("link");
//            String href = unwrap(link == null ? "" : link.text());
//            if (accept(href)) {
//                out.add(href);
//            }
//            if (out.size() >= limit) {
//                break;
//            }
//        }
//        return out;
//    }
//
//    private List<String> searchBingHtml(String query, int limit) {
//        String url = "https://cn.bing.com/search?q=" + encode(query) + "&setlang=zh-Hans";
//        String html = http.get(url);
//        List<String> out = new ArrayList<>();
//        if (StringUtils.isBlank(html)) {
//            return out;
//        }
//        Document doc = Jsoup.parse(html, url);
//        for (Element item : doc.select("li.b_algo")) {
//            String href = "";
//            Element a = item.selectFirst("h2 a[href]");
//            if (a != null) {
//                href = unwrap(a.absUrl("href"));
//            }
//            if (!accept(href)) {
//                href = citeToUrl(item.selectFirst("cite"));
//            }
//            if (accept(href)) {
//                out.add(href);
//            }
//            if (out.size() >= limit) {
//                break;
//            }
//        }
//        return out;
//    }
//
//    private List<String> searchDuckDuckGo(String query, int limit) {
//        String url = "https://html.duckduckgo.com/html/?q=" + encode(query);
//        String html = http.get(url);
//        List<String> out = new ArrayList<>();
//        if (StringUtils.isBlank(html)) {
//            return out;
//        }
//        Document doc = Jsoup.parse(html);
//        for (Element a : doc.select("a.result__a, a.result-link")) {
//            String href = unwrap(a.absUrl("href"));
//            if (accept(href)) {
//                out.add(href);
//            }
//            if (out.size() >= limit) {
//                break;
//            }
//        }
//        return out;
//    }
//
//    private String extractRedirectTarget(String html, String pageUrl) {
//        if (!looksLikeInterstitial(html)) {
//            return "";
//        }
//        Document doc = Jsoup.parse(html, pageUrl);
//        Element meta = doc.selectFirst("meta[http-equiv=refresh], meta[http-equiv=Refresh]");
//        if (meta != null) {
//            Matcher m = META_REFRESH.matcher(meta.attr("content"));
//            if (m.find()) {
//                String href = unwrap(abs(pageUrl, m.group(1)));
//                if (accept(href)) {
//                    return href;
//                }
//            }
//        }
//        for (Element a : doc.select("a[href]")) {
//            String label = a.text().toLowerCase(Locale.ROOT);
//            if (!(label.contains("click here") || label.contains("点击") || label.contains("继续")
//                    || label.contains("redirect"))) {
//                continue;
//            }
//            String href = unwrap(a.absUrl("href"));
//            if (accept(href)) {
//                return href;
//            }
//        }
//        List<Element> links = doc.select("a[href]");
//        if (links.size() == 1) {
//            String href = unwrap(links.get(0).absUrl("href"));
//            if (accept(href)) {
//                return href;
//            }
//        }
//        return "";
//    }
//
//    private String unwrap(String href) {
//        if (StringUtils.isBlank(href)) {
//            return "";
//        }
//        href = href.trim();
//        Matcher ddg = DDG_UDDG.matcher(href);
//        if (ddg.find()) {
//            href = decode(ddg.group(1));
//        }
//        String u = queryParam(href, "u");
//        if (StringUtils.isNotBlank(u)) {
//            String decoded = decodeBingU(u);
//            if (StringUtils.isNotBlank(decoded)) {
//                href = decoded;
//            }
//        }
//        String url = queryParam(href, "url");
//        if (StringUtils.startsWithIgnoreCase(url, "http")) {
//            href = url;
//        }
//        return href;
//    }
//
//    private String decodeBingU(String raw) {
//        String u = decode(raw);
//        if (StringUtils.startsWithIgnoreCase(u, "http")) {
//            return u;
//        }
//        if (u.startsWith("a1") || u.startsWith("a2")) {
//            u = u.substring(2);
//        }
//        String decoded = tryBase64(u);
//        if (StringUtils.startsWithIgnoreCase(decoded, "http")) {
//            return decoded;
//        }
//        return "";
//    }
//
//    private String tryBase64(String raw) {
//        String padded = raw.replace('-', '+').replace('_', '/');
//        int mod = padded.length() % 4;
//        if (mod > 0) {
//            padded = padded + "====".substring(mod);
//        }
//        try {
//            return new String(Base64.getDecoder().decode(padded), StandardCharsets.UTF_8).trim();
//        } catch (Exception e) {
//            return "";
//        }
//    }
//
//    private String citeToUrl(Element cite) {
//        if (cite == null) {
//            return "";
//        }
//        String text = cite.text().replace('\u203a', ' ').replace('›', ' ').trim();
//        Matcher m = HOST_RE.matcher(text);
//        if (!m.find()) {
//            return "";
//        }
//        String hostPath = m.group(1).replaceAll("[\\s].*$", "");
//        if (hostPath.startsWith("http")) {
//            return unwrap(hostPath);
//        }
//        return "https://" + hostPath;
//    }
//
//    private boolean accept(String url) {
//        if (StringUtils.isBlank(url) || !url.startsWith("http")) {
//            return false;
//        }
//        String host = hostOf(url);
//        if (host.isEmpty() || lowerEndsPdf(url)) {
//            return false;
//        }
//        for (String bad : SEARCH_HOST) {
//            if (host.equals(bad) || host.endsWith("." + bad)) {
//                return false;
//            }
//        }
//        for (String bad : BLOCK) {
//            if (host.equals(bad) || host.endsWith("." + bad)) {
//                return false;
//            }
//        }
//        return true;
//    }
//
//    private boolean looksLikeInterstitial(String html) {
//        if (StringUtils.isBlank(html)) {
//            return false;
//        }
//        String lower = html.toLowerCase(Locale.ROOT);
//        return lower.contains("does not redirect automatically")
//                || lower.contains("bing.com/ck/")
//                || (html.length() < 2500 && lower.contains("please") && lower.contains("click here"));
//    }
//
//    private static boolean lowerEndsPdf(String url) {
//        return url.toLowerCase(Locale.ROOT).contains(".pdf");
//    }
//
//    private static String hostOf(String url) {
//        try {
//            String host = URI.create(url).getHost();
//            return host == null ? "" : host.toLowerCase(Locale.ROOT);
//        } catch (Exception e) {
//            return "";
//        }
//    }
//
//    private static String queryParam(String url, String name) {
//        int q = url.indexOf('?');
//        if (q < 0) {
//            return "";
//        }
//        for (String part : url.substring(q + 1).split("&")) {
//            int eq = part.indexOf('=');
//            if (eq <= 0) {
//                continue;
//            }
//            if (name.equals(part.substring(0, eq))) {
//                return decode(part.substring(eq + 1));
//            }
//        }
//        return "";
//    }
//
//    private static String decode(String text) {
//        try {
//            return URLDecoder.decode(text, StandardCharsets.UTF_8);
//        } catch (Exception e) {
//            return text;
//        }
//    }
//
//    private static String abs(String base, String href) {
//        try {
//            return URI.create(base).resolve(href).toString();
//        } catch (Exception e) {
//            return href;
//        }
//    }
//
//    private static boolean sameUrl(String a, String b) {
//        return StringUtils.equalsIgnoreCase(StringUtils.removeEnd(a, "/"), StringUtils.removeEnd(b, "/"));
//    }
//
//    private static String abbreviate(String url) {
//        return StringUtils.abbreviate(url, 80);
//    }
//
//    private static String encode(String text) {
//        return URLEncoder.encode(text, StandardCharsets.UTF_8);
//    }
//}
