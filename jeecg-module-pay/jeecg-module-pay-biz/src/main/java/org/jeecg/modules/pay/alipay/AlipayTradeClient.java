package org.jeecg.modules.pay.alipay;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeAppPayRequest;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradeAppPayResponse;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.domain.AlipayTradeAppPayModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import cn.hutool.crypto.digest.DigestUtil;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.pay.config.AlipayProperties;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlipayTradeClient {

    private final AlipayProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private volatile AlipayClient client;
    private volatile String alipayPublicKey;

    @PostConstruct
    public void init() {
        if (!properties.isEnabled()) {
            log.info("支付宝支付未启用（alipay.enabled=false）");
            return;
        }
        try {
            ensureClient();
            //update-begin---author:xiaobai ---date:2026-09-30 for：【支付】启动时打印商户私钥指纹，便于核对线上是否已换密钥-----------
            log.info("支付宝客户端已初始化 appId={} merchantKeySha16={}",
                    properties.getAppId(), merchantKeyFingerprint());
            //update-end---author:xiaobai ---date:2026-09-30 for：【支付】启动时打印商户私钥指纹，便于核对线上是否已换密钥-----------
        } catch (Exception e) {
            log.warn("支付宝客户端初始化失败（可稍后配置密钥）: {}", e.getMessage());
        }
    }

    public boolean isReady() {
        return properties.isEnabled()
                && StringUtils.isNotBlank(properties.getAppId())
                && StringUtils.isNotBlank(resolvePrivateKey());
    }

    public String precreate(String outTradeNo, String subject, int amountFen, String body) {
        return precreate(outTradeNo, subject, amountFen, body, null);
    }

    public String precreate(String outTradeNo, String subject, int amountFen, String body, String notifyUrl) {
        ensureClient();
        if (amountFen <= 0) {
            throw new JeecgBootException("支付金额必须大于 0");
        }
        String notify = StringUtils.isNotBlank(notifyUrl) ? notifyUrl : properties.getNotifyUrl();
        if (StringUtils.isBlank(notify)) {
            throw new JeecgBootException("未配置 alipay.notify-url，无法发起扫码支付");
        }
        try {
            ObjectNode biz = objectMapper.createObjectNode();
            biz.put("out_trade_no", outTradeNo);
            biz.put("total_amount", fenToYuan(amountFen));
            biz.put("subject", StringUtils.abbreviate(StringUtils.defaultIfBlank(subject, "码上Offer会员"), 128));
            if (StringUtils.isNotBlank(body)) {
                biz.put("body", StringUtils.abbreviate(body, 128));
            }
            biz.put("product_code", "FACE_TO_FACE_PAYMENT");

            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            request.setNotifyUrl(notify);
            if (StringUtils.isNotBlank(properties.getReturnUrl())) {
                request.setReturnUrl(properties.getReturnUrl());
            }
            request.setBizContent(objectMapper.writeValueAsString(biz));

            AlipayTradePrecreateResponse resp = client.execute(request);
            if (resp == null || !resp.isSuccess()) {
                String msg = resp == null ? "无响应" : resp.getSubMsg() + " / " + resp.getMsg();
                throw new JeecgBootException("支付宝预下单失败: " + msg);
            }
            if (StringUtils.isBlank(resp.getQrCode())) {
                throw new JeecgBootException("支付宝未返回二维码");
            }
            log.info("支付宝预下单成功 outTradeNo={}", outTradeNo);
            return resp.getQrCode();
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("支付宝预下单异常: " + e.getMessage());
        }
    }

    /**
     * 鸿蒙 / App 收银台下单。只在本地签名，返回 orderStr，由客户端 SDK 拉起支付宝。
     */
    public String appPay(String outTradeNo, String subject, int amountFen, String body) {
        ensureClient();
        if (amountFen <= 0) {
            throw new JeecgBootException("支付金额必须大于 0");
        }
        if (StringUtils.isBlank(properties.getNotifyUrl())) {
            throw new JeecgBootException("未配置 alipay.notify-url，无法发起 App 支付");
        }
        try {
            //update-begin---author:xiaobai ---date:2026-09-30 for：【支付】App支付只传必填参数，避免选填项触发商家订单参数异常-----------
            AlipayTradeAppPayModel model = new AlipayTradeAppPayModel();
            model.setOutTradeNo(outTradeNo);
            model.setTotalAmount(fenToYuan(amountFen));
            model.setSubject(StringUtils.abbreviate(StringUtils.defaultIfBlank(subject, "码上Offer会员"), 32));
            model.setProductCode("QUICK_MSECURITY_PAY");

            AlipayTradeAppPayRequest request = new AlipayTradeAppPayRequest();
            request.setBizModel(model);
            request.setNotifyUrl(properties.getNotifyUrl());
            AlipayTradeAppPayResponse response = client.sdkExecute(request);
            if (response == null || StringUtils.isBlank(response.getBody())) {
                throw new JeecgBootException("支付宝未返回订单串");
            }
            log.info("支付宝 App 下单成功 outTradeNo={} amount={} subject={}", outTradeNo, fenToYuan(amountFen), model.getSubject());
            return response.getBody();
            //update-end---author:xiaobai ---date:2026-09-30 for：【支付】App支付只传必填参数，避免选填项触发商家订单参数异常-----------
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("支付宝 App 下单异常: " + e.getMessage());
        }
    }

    public AlipayTradeQueryResponse query(String outTradeNo) {
        ensureClient();
        try {
            ObjectNode biz = objectMapper.createObjectNode();
            biz.put("out_trade_no", outTradeNo);
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent(objectMapper.writeValueAsString(biz));
            AlipayTradeQueryResponse resp = client.execute(request);
            if (resp == null) {
                throw new JeecgBootException("支付宝查单无响应");
            }
            return resp;
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("支付宝查单异常: " + e.getMessage());
        }
    }

    public boolean verifyNotify(Map<String, String> params) {
        ensureClient();
        try {
            return AlipaySignature.rsaCheckV1(
                    params,
                    alipayPublicKey,
                    properties.getCharset(),
                    properties.getSignType());
        } catch (AlipayApiException e) {
            log.warn("支付宝验签异常: {}", e.getMessage());
            return false;
        }
    }

    private synchronized void ensureClient() {
        if (client != null) {
            return;
        }
        if (!properties.isEnabled()) {
            throw new JeecgBootException("支付宝支付未启用，请配置 alipay.enabled=true");
        }
        String privateKey = resolvePrivateKey();
        String publicKey = resolveAlipayPublicKey();
        if (StringUtils.isAnyBlank(properties.getAppId(), privateKey, publicKey)) {
            throw new JeecgBootException("支付宝 appId / 私钥 / 公钥未配置完整");
        }
        this.alipayPublicKey = stripPem(publicKey);
        this.client = new DefaultAlipayClient(
                properties.getGateway(),
                properties.getAppId(),
                stripPem(privateKey),
                properties.getFormat(),
                properties.getCharset(),
                this.alipayPublicKey,
                properties.getSignType());
    }

    private String resolvePrivateKey() {
        if (StringUtils.isNotBlank(properties.getPrivateKey())) {
            return properties.getPrivateKey().trim();
        }
        return readKeyMaterial(properties.getPrivateKeyPath());
    }

    private String resolveAlipayPublicKey() {
        if (StringUtils.isNotBlank(properties.getAlipayPublicKey())) {
            return properties.getAlipayPublicKey().trim();
        }
        return readKeyMaterial(properties.getAlipayPublicKeyPath());
    }

    private static String readKeyMaterial(String location) {
        if (StringUtils.isBlank(location)) {
            return "";
        }
        try {
            String trimmed = location.trim();
            if (trimmed.startsWith("classpath:") || trimmed.startsWith("file:")) {
                Resource resource = new DefaultResourceLoader().getResource(trimmed);
                if (!resource.exists()) {
                    throw new JeecgBootException("密钥文件不存在: " + trimmed);
                }
                try (InputStream in = resource.getInputStream()) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                }
            }
            Path path = Path.of(trimmed);
            if (Files.isRegularFile(path)) {
                return Files.readString(path, StandardCharsets.UTF_8).trim();
            }
            Resource resource = new DefaultResourceLoader().getResource("classpath:" + trimmed);
            if (resource.exists()) {
                try (InputStream in = resource.getInputStream()) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                }
            }
            throw new JeecgBootException("密钥文件不存在: " + trimmed);
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("读取密钥失败: " + e.getMessage());
        }
    }

    private String merchantKeyFingerprint() {
        String privateKey = stripPem(resolvePrivateKey());
        if (StringUtils.isBlank(privateKey)) {
            return "";
        }
        String sha = DigestUtil.sha256Hex(privateKey);
        return sha.substring(0, Math.min(16, sha.length()));
    }

    private static String stripPem(String key) {
        if (key == null) {
            return "";
        }
        return key
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");
    }

    static String fenToYuan(int fen) {
        return String.format(java.util.Locale.ROOT, "%.2f", fen / 100.0);
    }
}
