package org.jeecg.common.util;

import io.minio.AbortMultipartUploadArgs;
import io.minio.BucketExistsArgs;
import io.minio.ByteBuffer;
import io.minio.CompleteMultipartUploadArgs;
import io.minio.CreateMultipartUploadArgs;
import io.minio.Http;
import io.minio.ListPartsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioAsyncClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.UploadPartArgs;
import io.minio.messages.Part;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.constant.SymbolConstant;
import org.jeecg.common.util.filter.SsrfFileTypeFilter;
import org.jeecg.common.util.filter.StrAttackFilter;
import org.jeecg.config.oss.RustfsConfig;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * RustFS（S3 兼容）文件存储工具。
 * 使用 MinIO Async SDK 访问 RustFS，支持普通上传与 S3 Multipart 分片上传。
 */
@Slf4j
public class RustfsUtil {

    private static RustfsConfig config;
    private static MinioAsyncClient client;
    private static volatile boolean bucketReady = false;

    /** 浏览器通过 /rustfs/ 直接拉文件，桶需要允许匿名 GetObject */
    private static final String PUBLIC_READ_POLICY = """
            {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":"*","Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}
            """;

    private RustfsUtil() {
    }

    public static void init(RustfsConfig cfg) {
        config = cfg;
        client = MinioAsyncClient.builder()
                .endpoint(cfg.getEndpoint())
                .credentials(cfg.getAccessKey(), cfg.getSecretKey())
                .region(cfg.getRegion())
                .build();
    }

    public static RustfsConfig getConfig() {
        return config;
    }

    public static MinioAsyncClient getClient() {
        if (client == null) {
            throw new IllegalStateException("RustFS 未初始化，请检查 jeecg.rustfs 配置");
        }
        return client;
    }

    public static String getBucket() {
        return getConfig().getBucketName();
    }

    public static String urlOf(String objectKey) {
        return getConfig().urlOf(objectKey);
    }

    /** 桶不存在时自动创建 */
    public static synchronized void ensureBucket() throws Exception {
        if (bucketReady) {
            return;
        }
        String bucket = getBucket();
        boolean exists = getClient().bucketExists(BucketExistsArgs.builder().bucket(bucket).build()).get();
        if (!exists) {
            getClient().makeBucket(MakeBucketArgs.builder().bucket(bucket).build()).get();
            log.info("RustFS bucket created: {}", bucket);
        }
        getClient().setBucketPolicy(SetBucketPolicyArgs.builder()
                .bucket(bucket)
                .config(String.format(PUBLIC_READ_POLICY, bucket))
                .build()).get();
        log.info("RustFS bucket public read enabled: {}", bucket);
        bucketReady = true;
    }

    public static String upload(MultipartFile file, String bizPath) throws Exception {
        String safeBiz = bizPath == null ? "" : StrAttackFilter.filter(bizPath);
        SsrfFileTypeFilter.checkUploadFileType(file, safeBiz);
        String orgName = file.getOriginalFilename();
        if (orgName == null || orgName.isEmpty()) {
            orgName = file.getName();
        }
        String objectKey = buildObjectName(safeBiz, CommonUtils.getFileName(orgName));
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        try (InputStream in = file.getInputStream()) {
            ensureBucket();
            getClient().putObject(PutObjectArgs.builder()
                    .bucket(getBucket())
                    .object(objectKey)
                    .contentType(contentType)
                    .stream(in, file.getSize(), -1L)
                    .build()).get();
        }
        return urlOf(objectKey);
    }

    /** 供 uploadOnlineImage 使用：按相对路径写入 */
    public static String upload(InputStream in, String relativePath) throws Exception {
        String key = relativePath.startsWith("/") ? relativePath.substring(1) : relativePath;
        try {
            ensureBucket();
            getClient().putObject(PutObjectArgs.builder()
                    .bucket(getBucket())
                    .object(key)
                    .contentType("application/octet-stream")
                    .stream(in, (long) in.available(), -1L)
                    .build()).get();
        } finally {
            in.close();
        }
        return urlOf(key);
    }

    public static String upload(InputStream in, String bizPath, String fileName, String contentType) throws Exception {
        String safeBiz = bizPath == null ? "" : StrAttackFilter.filter(bizPath);
        String objectKey = buildObjectName(safeBiz, CommonUtils.getFileName(fileName));
        try {
            ensureBucket();
            getClient().putObject(PutObjectArgs.builder()
                    .bucket(getBucket())
                    .object(objectKey)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .stream(in, (long) in.available(), -1L)
                    .build()).get();
        } finally {
            in.close();
        }
        return urlOf(objectKey);
    }

    public static String buildObjectName(String bizPath, String fileName) {
        String name = fileName;
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot) + "_" + System.currentTimeMillis() + name.substring(dot);
        } else {
            name = name + "_" + System.currentTimeMillis();
        }
        if (bizPath == null || bizPath.isEmpty()) {
            return name;
        }
        String prefix = bizPath;
        if (prefix.startsWith(SymbolConstant.SINGLE_SLASH)) {
            prefix = prefix.substring(1);
        }
        if (!prefix.endsWith(SymbolConstant.SINGLE_SLASH)) {
            prefix = prefix + "/";
        }
        return prefix + name;
    }

    // ---------------- Multipart（分片/断点续传） ----------------

    public static String createMultipart(String objectKey, String contentType) throws Exception {
        ensureBucket();
        Http.Headers headers = new Http.Headers(Http.Headers.CONTENT_TYPE,
                contentType == null ? "application/octet-stream" : contentType);
        return getClient().createMultipartUpload(CreateMultipartUploadArgs.builder()
                .bucket(getBucket())
                .object(objectKey)
                .headers(headers)
                .build()).get().result().uploadId();
    }

    public static Part uploadPart(String objectKey, String uploadId, int partNumber, byte[] data) throws Exception {
        ByteBuffer buffer = new ByteBuffer(data.length);
        buffer.write(data);
        return getClient().uploadPart(UploadPartArgs.builder()
                .bucket(getBucket())
                .object(objectKey)
                .uploadId(uploadId)
                .partNumber(partNumber)
                .buffer(buffer)
                .build()).get().part();
    }

    public static String completeMultipart(String objectKey, String uploadId, List<Part> parts) throws Exception {
        getClient().completeMultipartUpload(CompleteMultipartUploadArgs.builder()
                .bucket(getBucket())
                .object(objectKey)
                .uploadId(uploadId)
                .parts(parts.toArray(new Part[0]))
                .build()).get(60, TimeUnit.SECONDS);
        return urlOf(objectKey);
    }

    public static void abortMultipart(String objectKey, String uploadId) {
        try {
            getClient().abortMultipartUpload(AbortMultipartUploadArgs.builder()
                    .bucket(getBucket())
                    .object(objectKey)
                    .uploadId(uploadId)
                    .build()).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("abort multipart failed: {}", e.getMessage());
        }
    }
}
