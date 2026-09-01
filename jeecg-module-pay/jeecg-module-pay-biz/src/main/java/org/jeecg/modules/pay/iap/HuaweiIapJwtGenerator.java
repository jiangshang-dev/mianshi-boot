package org.jeecg.modules.pay.iap;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.pay.config.HuaweiIapProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 按华为官方样例生成 IAP 服务端 JWT（ES256 + SHA-256 digest）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuaweiIapJwtGenerator {

    private static final long ACTIVE_SECONDS = 3600;

    private final HuaweiIapProperties properties;
    private final AtomicReference<ECPrivateKey> cachedKey = new AtomicReference<>();

    public String generate(String bodyJson) {
        ensureConfigured();
        try {
            ECPrivateKey key = loadPrivateKey();
            long now = System.currentTimeMillis() / Duration.ofSeconds(1).toMillis();
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("alg", "ES256");
            header.put("typ", "JWT");
            header.put("kid", properties.getKeyId());

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("iss", properties.getIssuerId());
            payload.put("aud", "iap-v1");
            payload.put("iat", now);
            payload.put("exp", now + ACTIVE_SECONDS);
            payload.put("aid", properties.getAppId());
            payload.put("digest", DigestUtils.sha256Hex(bodyJson));

            return JWT.create()
                    .withHeader(header)
                    .withPayload(payload)
                    .sign(Algorithm.ECDSA256(null, key));
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            log.error("生成华为 IAP JWT 失败", e);
            throw new JeecgBootException("生成华为 IAP 签名失败");
        }
    }

    public void ensureConfigured() {
        if (StringUtils.isAnyBlank(properties.getIssuerId(), properties.getKeyId(),
                properties.getAppId(), properties.getPrivateKeyPath())) {
            throw new JeecgBootException("华为 IAP 密钥未配置，请检查 huawei.iap.*");
        }
    }

    private ECPrivateKey loadPrivateKey() throws Exception {
        ECPrivateKey cached = cachedKey.get();
        if (cached != null) {
            return cached;
        }
        Path path = Path.of(properties.getPrivateKeyPath());
        if (!Files.isRegularFile(path)) {
            throw new JeecgBootException("华为 IAP 私钥文件不存在: " + path.getFileName());
        }
        String pem = Files.readString(path, StandardCharsets.UTF_8)
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] pkcs8 = Base64.getDecoder().decode(pem);
        KeyFactory factory = KeyFactory.getInstance("EC");
        ECPrivateKey key = (ECPrivateKey) factory.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        cachedKey.compareAndSet(null, key);
        log.info("已加载华为 IAP 私钥 kid={}", properties.getKeyId());
        return cachedKey.get();
    }
}
