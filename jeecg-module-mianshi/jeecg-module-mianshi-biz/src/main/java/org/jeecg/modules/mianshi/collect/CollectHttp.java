//package org.jeecg.modules.mianshi.collect;
//
//import lombok.extern.slf4j.Slf4j;
//import org.jeecg.modules.mianshi.config.CoCollectProperties;
//
//import java.net.URI;
//import java.net.http.HttpClient;
//import java.net.http.HttpRequest;
//import java.net.http.HttpResponse;
//import java.time.Duration;
//import java.util.LinkedHashMap;
//import java.util.Map;
//
//@Slf4j
//public class CollectHttp {
//
//    private final CoCollectProperties properties;
//    private final HttpClient client;
//    private long lastAt;
//
//    public CollectHttp(CoCollectProperties properties) {
//        this.properties = properties;
//        this.client = HttpClient.newBuilder()
//                .version(HttpClient.Version.HTTP_1_1)
//                .followRedirects(HttpClient.Redirect.ALWAYS)
//                .connectTimeout(Duration.ofMillis(properties.getTimeoutMs()))
//                .build();
//    }
//
//    public String get(String url) {
//        return get(url, Map.of());
//    }
//
//    public String get(String url, Map<String, String> extraHeaders) {
//        throttle();
//        try {
//            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
//                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
//                    .GET();
//            mergeHeaders(defaultGetHeaders(), extraHeaders).forEach(builder::header);
//            HttpResponse<String> resp = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
//            if (resp.statusCode() != 200) {
//                log.warn("采集 GET {} -> {}", url, resp.statusCode());
//                return "";
//            }
//            return resp.body() == null ? "" : resp.body();
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            return "";
//        } catch (Exception e) {
//            log.warn("采集 GET 失败 {}: {}", url, e.getMessage());
//            return "";
//        }
//    }
//
//    public String postJson(String url, String json, Map<String, String> extraHeaders) {
//        throttle();
//        try {
//            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
//                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
//                    .POST(HttpRequest.BodyPublishers.ofString(json));
//            mergeHeaders(defaultPostHeaders(), extraHeaders).forEach(builder::header);
//            HttpResponse<String> resp = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
//            if (resp.statusCode() != 200) {
//                log.warn("采集 POST {} -> {}", url, resp.statusCode());
//                return "";
//            }
//            return resp.body() == null ? "" : resp.body();
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            return "";
//        } catch (Exception e) {
//            log.warn("采集 POST 失败 {}: {}", url, e.getMessage());
//            return "";
//        }
//    }
//
//    private Map<String, String> defaultGetHeaders() {
//        Map<String, String> headers = new LinkedHashMap<>();
//        headers.put("User-Agent", properties.getUserAgent());
//        headers.put("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8");
//        headers.put("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
//        return headers;
//    }
//
//    private Map<String, String> defaultPostHeaders() {
//        Map<String, String> headers = new LinkedHashMap<>();
//        headers.put("User-Agent", properties.getUserAgent());
//        headers.put("Content-Type", "application/json; charset=UTF-8");
//        headers.put("Accept", "application/json,text/plain,*/*");
//        headers.put("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
//        return headers;
//    }
//
//    private Map<String, String> mergeHeaders(Map<String, String> defaults, Map<String, String> extra) {
//        Map<String, String> headers = new LinkedHashMap<>(defaults);
//        if (extra != null) {
//            extra.forEach(headers::put);
//        }
//        return headers;
//    }
//
//    private synchronized void throttle() {
//        long wait = properties.getIntervalMs() - (System.currentTimeMillis() - lastAt);
//        if (wait > 0) {
//            try {
//                Thread.sleep(wait);
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//            }
//        }
//        lastAt = System.currentTimeMillis();
//    }
//}
