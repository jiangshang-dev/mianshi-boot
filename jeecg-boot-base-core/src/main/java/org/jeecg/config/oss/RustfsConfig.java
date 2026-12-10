package org.jeecg.config.oss;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.util.RustfsUtil;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * RustFS（S3 兼容）文件存储配置。
 * 仅当 jeecg.uploadType=rustfs 时用于上传；历史 minio/alioss 配置不受影响。
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "jeecg.rustfs")
public class RustfsConfig {

    private String endpoint = "http://127.0.0.1:9006";
    private String accessKey;
    private String secretKey;
    private String bucketName;
    private String region = "us-east-1";
    /** 对外访问域名，为空时按 endpoint/bucket/object 拼接 */
    private String publicDomain;
    /** true: endpoint/bucket/object；false: bucket.endpoint/object */
    private boolean pathStyle = true;

    @PostConstruct
    public void init() {
        if (StringUtils.isBlank(endpoint)) {
            throw new IllegalStateException("jeecg.rustfs.endpoint 未配置");
        }
        if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
            endpoint = "http://" + endpoint;
        }
        while (endpoint.endsWith("/")) {
            endpoint = endpoint.substring(0, endpoint.length() - 1);
        }
        if (StringUtils.isBlank(bucketName)) {
            throw new IllegalStateException("jeecg.rustfs.bucket-name 未配置");
        }
        RustfsUtil.init(this);
        log.info("RustFS storage initialized, endpoint={}, bucket={}, pathStyle={}", endpoint, bucketName, pathStyle);
        try {
            RustfsUtil.ensureBucket();
        } catch (Exception e) {
            log.warn("RustFS 桶公开读策略暂未生效，上传时会再试: {}", e.toString());
        }
    }

    public String urlOf(String objectKey) {
        String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        if (StringUtils.isNotBlank(publicDomain)) {
            String domain = publicDomain.endsWith("/") ? publicDomain.substring(0, publicDomain.length() - 1) : publicDomain;
            return domain + "/" + key;
        }
        if (pathStyle) {
            return endpoint + "/" + bucketName + "/" + key;
        }
        String scheme = endpoint.startsWith("https://") ? "https" : "http";
        String hostPort = endpoint.substring(endpoint.indexOf("://") + 3);
        return scheme + "://" + bucketName + "." + hostPort + "/" + key;
    }
}
