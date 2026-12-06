package org.jeecg.modules.system.controller;

import com.alibaba.fastjson.JSONObject;
import io.minio.messages.Part;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.util.RustfsUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * RustFS 分片上传 / 断点续传。
 * 会话存 Redis（24h），分片由 RustFS 侧 Multipart 管理，服务重启后仍可续传。
 */
@Slf4j
@Tag(name = "文件分片上传")
@RestController
@RequestMapping("/sys/common/upload")
@RequiredArgsConstructor
public class FileChunkController {

    private static final String SESSION_KEY = "rustfs:chunk:";
    private static final String PART_KEY = "rustfs:chunk:parts:";
    private static final String FINGERPRINT_KEY = "rustfs:chunk:fp:";
    private static final long EXPIRE_HOURS = 24;
    private static final long MAX_CHUNKS = 10000;

    private final StringRedisTemplate redisTemplate;

    @Operation(summary = "初始化分片上传")
    @PostMapping("/init")
    public Result<Map<String, Object>> init(@RequestBody Map<String, Object> body, HttpServletRequest request) throws Exception {
        String fileName = str(body.get("fileName"));
        long fileSize = longVal(body.get("fileSize"));
        long chunkSize = longVal(body.get("chunkSize"));
        String biz = str(body.get("biz"));
        String fingerprint = str(body.get("fingerprint"));
        String contentType = str(body.get("contentType"));
        if (fileName.isEmpty() || fileSize <= 0) {
            return Result.error("fileName / fileSize 不能为空");
        }
        if (chunkSize < 5 * 1024 * 1024) {
            chunkSize = 5 * 1024 * 1024;
        }
        int totalParts = (int) Math.ceil((double) fileSize / chunkSize);
        if (totalParts > MAX_CHUNKS) {
            return Result.error("分片数量超过上限");
        }

        String owner = ownerKey(request);
        if (!fingerprint.isEmpty()) {
            String existsId = redisTemplate.opsForValue().get(FINGERPRINT_KEY + owner + ":" + fingerprint);
            if (existsId != null) {
                String json = redisTemplate.opsForValue().get(SESSION_KEY + existsId);
                if (json != null) {
                    JSONObject session = JSONObject.parseObject(json);
                    return Result.OK(buildStatus(session));
                }
            }
        }

        String ext = "";
        int dot = fileName.lastIndexOf('.');
        if (dot > -1) {
            ext = fileName.substring(dot).toLowerCase();
        }
        String dir = (biz == null || biz.isEmpty()) ? "upload" : biz;
        if (dir.startsWith("/")) {
            dir = dir.substring(1);
        }
        if (dir.endsWith("/")) {
            dir = dir.substring(0, dir.length() - 1);
        }
        String objectKey = dir + "/" + UUID.randomUUID().toString().replace("-", "") + ext;
        String s3UploadId = RustfsUtil.createMultipart(objectKey, contentType);

        String uploadId = UUID.randomUUID().toString().replace("-", "");
        JSONObject session = new JSONObject();
        session.put("uploadId", uploadId);
        session.put("objectKey", objectKey);
        session.put("s3UploadId", s3UploadId);
        session.put("fileName", fileName);
        session.put("fileSize", fileSize);
        session.put("chunkSize", chunkSize);
        session.put("totalParts", totalParts);
        session.put("contentType", contentType);
        session.put("fingerprint", fingerprint);
        session.put("owner", owner);
        session.put("createdAt", System.currentTimeMillis());
        redisTemplate.opsForValue().set(SESSION_KEY + uploadId, session.toJSONString(), EXPIRE_HOURS, TimeUnit.HOURS);
        if (!fingerprint.isEmpty()) {
            redisTemplate.opsForValue().set(FINGERPRINT_KEY + owner + ":" + fingerprint, uploadId, EXPIRE_HOURS, TimeUnit.HOURS);
        }
        return Result.OK(buildStatus(session));
    }

    @Operation(summary = "上传分片")
    @PostMapping("/chunk")
    public Result<Map<String, Object>> chunk(@RequestParam String uploadId,
                                             @RequestParam int partNumber,
                                             @RequestParam("file") MultipartFile file,
                                             HttpServletRequest request) throws Exception {
        JSONObject session = loadSession(uploadId);
        if (session == null) {
            return Result.error("上传会话不存在或已过期");
        }
        if (!session.getString("owner").equals(ownerKey(request))) {
            return Result.error("无权操作该上传任务");
        }
        if (partNumber < 1 || partNumber > session.getIntValue("totalParts")) {
            return Result.error("分片序号不合法");
        }
        byte[] data = file.getBytes();
        Part part = RustfsUtil.uploadPart(session.getString("objectKey"), session.getString("s3UploadId"), partNumber, data);
        String partsKey = PART_KEY + uploadId;
        redisTemplate.opsForHash().put(partsKey, String.valueOf(partNumber), part.etag());
        redisTemplate.expire(partsKey, EXPIRE_HOURS, TimeUnit.HOURS);
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("partNumber", partNumber);
        dataMap.put("etag", part.etag());
        dataMap.put("size", data.length);
        return Result.OK(dataMap);
    }

    @Operation(summary = "查询已上传分片")
    @GetMapping("/status")
    public Result<Map<String, Object>> status(@RequestParam String uploadId, HttpServletRequest request) throws Exception {
        JSONObject session = loadSession(uploadId);
        if (session == null) {
            return Result.error("上传会话不存在或已过期");
        }
        if (!session.getString("owner").equals(ownerKey(request))) {
            return Result.error("无权操作该上传任务");
        }
        return Result.OK(buildStatus(session));
    }

    @Operation(summary = "完成分片上传")
    @PostMapping("/complete")
    public Result<Map<String, Object>> complete(@RequestParam String uploadId, HttpServletRequest request) throws Exception {
        JSONObject session = loadSession(uploadId);
        if (session == null) {
            return Result.error("上传会话不存在或已过期");
        }
        if (!session.getString("owner").equals(ownerKey(request))) {
            return Result.error("无权操作该上传任务");
        }
        String objectKey = session.getString("objectKey");
        String s3UploadId = session.getString("s3UploadId");
        Map<Object, Object> uploadedMap = redisTemplate.opsForHash().entries(PART_KEY + uploadId);
        if (uploadedMap.isEmpty()) {
            return Result.error("没有已上传的分片");
        }
        if (uploadedMap.size() < session.getIntValue("totalParts")) {
            return Result.error("分片未上传完整，已上传 " + uploadedMap.size() + "/" + session.getIntValue("totalParts"));
        }
        List<Part> parts = new ArrayList<>();
        for (int i = 1; i <= session.getIntValue("totalParts"); i++) {
            Object etag = uploadedMap.get(String.valueOf(i));
            if (etag == null) {
                return Result.error("缺少分片 " + i);
            }
            parts.add(new Part(i, String.valueOf(etag)));
        }
        String fileUrl = RustfsUtil.completeMultipart(objectKey, s3UploadId, parts);
        redisTemplate.delete(SESSION_KEY + uploadId);
        redisTemplate.delete(PART_KEY + uploadId);
        redisTemplate.delete(FINGERPRINT_KEY + session.getString("owner") + ":" + session.getString("fingerprint"));
        Map<String, Object> data = new HashMap<>();
        data.put("fileUrl", fileUrl);
        data.put("objectKey", objectKey);
        data.put("fileName", session.getString("fileName"));
        data.put("fileSize", session.getLongValue("fileSize"));
        return Result.OK(data);
    }

    @Operation(summary = "取消分片上传")
    @RequestMapping(value = "/abort", method = {RequestMethod.DELETE, RequestMethod.POST})
    public Result<String> abort(@RequestParam String uploadId) {
        JSONObject session = loadSession(uploadId);
        if (session != null) {
            RustfsUtil.abortMultipart(session.getString("objectKey"), session.getString("s3UploadId"));
            redisTemplate.delete(SESSION_KEY + uploadId);
            redisTemplate.delete(PART_KEY + uploadId);
        }
        return Result.OK("已取消");
    }

    private JSONObject loadSession(String uploadId) {
        String json = redisTemplate.opsForValue().get(SESSION_KEY + uploadId);
        return json == null ? null : JSONObject.parseObject(json);
    }

    private Map<String, Object> buildStatus(JSONObject session) {
        List<Integer> uploaded = new ArrayList<>();
        Map<Object, Object> uploadedMap = redisTemplate.opsForHash().entries(PART_KEY + session.getString("uploadId"));
        for (Object key : uploadedMap.keySet()) {
            uploaded.add(Integer.parseInt(String.valueOf(key)));
        }
        uploaded.sort(Integer::compareTo);
        Map<String, Object> data = new HashMap<>();
        data.put("uploadId", session.getString("uploadId"));
        data.put("objectKey", session.getString("objectKey"));
        data.put("fileName", session.getString("fileName"));
        data.put("fileSize", session.getLongValue("fileSize"));
        data.put("chunkSize", session.getLongValue("chunkSize"));
        data.put("totalParts", session.getIntValue("totalParts"));
        data.put("uploadedParts", uploaded);
        return data;
    }

    private String ownerKey(HttpServletRequest request) {
        String token = request.getHeader("X-Access-Token");
        return token == null ? "anonymous" : Integer.toHexString(token.hashCode());
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private long longVal(Object v) {
        if (v == null) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
