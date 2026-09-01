package org.jeecg.modules.pay.iap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.pay.config.HuaweiIapProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class HuaweiIapClient {

    private static final String ORDER_QUERY = "/order/harmony/v1/application/order/status/query";
    private static final String ORDER_CONFIRM = "/order/harmony/v1/application/purchase/shipped/confirm";

    private final HuaweiIapProperties properties;
    private final HuaweiIapJwtGenerator jwtGenerator;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public JsonNode queryOrder(String purchaseOrderId, String purchaseToken) {
        String body = orderBody(purchaseOrderId, purchaseToken);
        String raw = post(ORDER_QUERY, body);
        log.info("华为 IAP 查单 orderId={} httpBodyLen={}", purchaseOrderId, raw.length());
        try {
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            throw new JeecgBootException("解析华为 IAP 查单结果失败");
        }
    }

    public void confirmOrder(String purchaseOrderId, String purchaseToken) {
        try {
            String raw = post(ORDER_CONFIRM, orderBody(purchaseOrderId, purchaseToken));
            log.info("华为 IAP 确认发货 orderId={} respLen={}", purchaseOrderId, raw.length());
        } catch (Exception e) {
            log.warn("华为 IAP 确认发货失败 orderId={} msg={}", purchaseOrderId, e.getMessage());
        }
    }

    public JsonNode decodeJwsPayload(String jws) {
        if (StringUtils.isBlank(jws)) {
            throw new JeecgBootException("购买凭证为空");
        }
        String[] parts = jws.split("\\.");
        if (parts.length < 2) {
            throw new JeecgBootException("购买凭证格式不正确");
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(padBase64(parts[1]));
            return objectMapper.readTree(new String(decoded, StandardCharsets.UTF_8));
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("解析购买凭证失败");
        }
    }

    public String extractJwsPurchaseOrder(String purchaseData) {
        if (StringUtils.isBlank(purchaseData)) {
            return "";
        }
        String trimmed = purchaseData.trim();
        if (!trimmed.startsWith("{")) {
            return trimmed;
        }
        try {
            JsonNode node = objectMapper.readTree(trimmed);
            return text(node, "jwsPurchaseOrder");
        } catch (Exception e) {
            return "";
        }
    }

    public static String text(JsonNode node, String field) {
        if (node == null || node.get(field) == null || node.get(field).isNull()) {
            return "";
        }
        return StringUtils.trimToEmpty(node.get(field).asText());
    }

    private String orderBody(String purchaseOrderId, String purchaseToken) {
        try {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("purchaseOrderId", purchaseOrderId);
            map.put("purchaseToken", purchaseToken);
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            throw new JeecgBootException("构造华为 IAP 请求失败");
        }
    }

    private String post(String path, String jsonBody) {
        jwtGenerator.ensureConfigured();
        String jwt = jwtGenerator.generate(jsonBody);
        String url = StringUtils.removeEnd(properties.getRootUrl(), "/") + path;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Authorization", "Bearer " + jwt)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 401) {
                throw new JeecgBootException("华为 IAP JWT 鉴权失败，请检查 Issuer ID / Key ID / 私钥");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("华为 IAP HTTP {} path={} body={}", response.statusCode(), path,
                        StringUtils.abbreviate(response.body(), 400));
                throw new JeecgBootException("华为 IAP 接口返回 " + response.statusCode());
            }
            return StringUtils.defaultString(response.body());
        } catch (JeecgBootException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new JeecgBootException("调用华为 IAP 被中断");
        } catch (Exception e) {
            log.error("调用华为 IAP 失败 path={}", path, e);
            throw new JeecgBootException("调用华为 IAP 失败");
        }
    }

    private static String padBase64(String value) {
        int mod = value.length() % 4;
        if (mod == 0) {
            return value;
        }
        return value + "====".substring(mod);
    }
}
