package org.jeecg.modules.mianshi.collect;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.constant.CommonConstant;
import org.jeecg.common.util.oss.OssBootUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * 读取知识库 / 额外截图在 Jeecg JUpload 里存下的文件。
 * 路径可能是本地相对路径、OSS key、或完整 http(s) URL；都失败才返回 null，
 * 采集页会显示「文件读不到」，这和「识别不到内容」不是一回事。
 */
@Slf4j
@Component
public class MaterialFileLoader {

    public record LoadedFile(String name, String stored, byte[] data) {
    }

    @Value("${jeecg.path.upload:}")
    private String uploadPath;

    @Value("${jeecg.uploadType:local}")
    private String uploadType;

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public LoadedFile load(String stored) {
        String url = StringUtils.trimToEmpty(stored);
        int comma = url.indexOf(',');
        if (comma > 0 && !url.startsWith("http") && url.contains("http")) {
            url = url.substring(0, comma);
        }
        if (url.isEmpty()) {
            return null;
        }
        String name = MaterialParser.fileNameOf(url);
        byte[] data = readBytes(url);
        if (data == null || data.length == 0) {
            log.warn("知识库文件读取失败 {}", StringUtils.abbreviate(url, 120));
            return null;
        }
        return new LoadedFile(name, url, data);
    }

    private byte[] readBytes(String stored) {
        if (stored.startsWith("http://") || stored.startsWith("https://")) {
            byte[] remote = httpGet(stored);
            if (remote != null && remote.length > 0) {
                return remote;
            }
            return readOss(stored);
        }
        if (CommonConstant.UPLOAD_TYPE_LOCAL.equals(uploadType) && StringUtils.isNotBlank(uploadPath)) {
            try {
                Path path = Path.of(uploadPath, stored.replaceFirst("^/+", ""));
                if (Files.exists(path)) {
                    return Files.readAllBytes(path);
                }
            } catch (Exception e) {
                log.warn("本地素材读取失败 {}", e.getMessage());
            }
        }
        byte[] oss = readOss(stored);
        if (oss != null && oss.length > 0) {
            return oss;
        }
        if (StringUtils.isNotBlank(uploadPath)) {
            try {
                Path path = Path.of(uploadPath, stored.replaceFirst("^/+", ""));
                if (Files.exists(path)) {
                    return Files.readAllBytes(path);
                }
            } catch (Exception e) {
                log.warn("本地素材兜底读取失败 {}", e.getMessage());
            }
        }
        return new byte[0];
    }

    private byte[] readOss(String stored) {
        try (InputStream in = OssBootUtil.getOssFile(stored, null)) {
            if (in == null) {
                return new byte[0];
            }
            return in.readAllBytes();
        } catch (Exception e) {
            log.warn("OSS 素材读取失败 {}", e.getMessage());
            return new byte[0];
        }
    }

    private byte[] httpGet(String url) {
        try {
            HttpResponse<byte[]> resp = http.send(
                    HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return resp.body();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("下载素材失败 {}: {}", StringUtils.abbreviate(url, 80), e.getMessage());
        }
        return new byte[0];
    }
}
