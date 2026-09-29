package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoResume;
import org.jeecg.modules.mianshi.mapper.CoResumeMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

@Slf4j
@Service
public class CoResumeService extends ServiceImpl<CoResumeMapper, CoResume> {

    @Value("${jeecg.path.upload:}")
    private String uploadpath;

    public CoResume getCurrent(String userId) {
        if (StringUtils.isBlank(userId)) {
            return null;
        }
        return lambdaQuery()
                .eq(CoResume::getUserId, userId)
                .eq(CoResume::getIsCurrent, 1)
                .orderByDesc(CoResume::getUpdateTime)
                .last("limit 1")
                .one();
    }

    public CoResume upsertCurrent(String userId, String fileName, Long fileSize, String mimeType,
                                  String textPreview, String textContent) {
        return upsertCurrent(userId, fileName, fileSize, mimeType, textPreview, textContent, null);
    }

    public CoResume upsertCurrent(String userId, String fileName, Long fileSize, String mimeType,
                                  String textPreview, String textContent, String fileUrl) {
        CoResume current = getCurrent(userId);
        Date now = new Date();
        if (current == null) {
            current = new CoResume();
            current.setUserId(userId);
            current.setCreateTime(now);
            current.setIsCurrent(1);
        }
        current.setFileName(StringUtils.defaultIfBlank(fileName, "resume.txt"));
        current.setFileSize(fileSize == null ? 0L : fileSize);
        current.setMimeType(mimeType);
        if (StringUtils.isNotBlank(fileUrl)) {
            current.setFileUrl(fileUrl);
        }
        String preview = StringUtils.defaultString(textPreview);
        if (preview.length() > 2000) {
            preview = preview.substring(0, 2000);
        }
        String content = ResumeTextExtractor.parsed(textContent) ? textContent : "";
        current.setTextContent(content);
        boolean parsed = ResumeTextExtractor.parsed(content);
        current.setParseStatus(parsed ? "done" : "pending");
        if (parsed) {
            current.setParseError(null);
            current.setTextPreview(ResumeTextExtractor.parsed(preview) ? preview : ResumeTextExtractor.preview(content));
        } else {
            current.setParseError("未能解析出正文");
            current.setTextPreview(ResumeTextExtractor.UNPARSED_MESSAGE);
        }
        current.setUpdateTime(now);
        saveOrUpdate(current);
        return current;
    }

    /**
     * 当前简历还没有正文时，用已保存的本地文件再解析一次，并写回 co_resume。
     */
    public CoResume ensureParsed(String userId) {
        CoResume current = getCurrent(userId);
        if (current == null || ResumeTextExtractor.parsed(current.getTextContent())) {
            return current;
        }
        if ("failed".equals(current.getParseStatus())) {
            return current;
        }
        String extracted = readLocalFile(current);
        if (ResumeTextExtractor.parsed(extracted)) {
            current.setTextContent(extracted);
            current.setTextPreview(ResumeTextExtractor.preview(extracted));
            current.setParseStatus("done");
            current.setParseError(null);
            current.setUpdateTime(new Date());
            updateById(current);
            return current;
        }
        current.setTextContent("");
        current.setTextPreview(ResumeTextExtractor.UNPARSED_MESSAGE);
        current.setParseStatus("failed");
        current.setParseError("未能解析出正文");
        current.setUpdateTime(new Date());
        updateById(current);
        log.info("简历未能解析出正文 userId={} file={}", userId, current.getFileName());
        return current;
    }

    private String readLocalFile(CoResume resume) {
        String fileUrl = StringUtils.trimToEmpty(resume.getFileUrl()).replace('\\', '/');
        if (fileUrl.isEmpty() || fileUrl.startsWith("http://") || fileUrl.startsWith("https://")
                || StringUtils.isBlank(uploadpath)) {
            return "";
        }
        try {
            Path root = Path.of(uploadpath).toAbsolutePath().normalize();
            Path target = root.resolve(fileUrl).normalize();
            if (!target.startsWith(root) || !Files.isRegularFile(target)) {
                log.warn("简历文件不在上传目录 fileUrl={}", fileUrl);
                return "";
            }
            return ResumeTextExtractor.extract(target, resume.getFileName());
        } catch (Exception e) {
            log.warn("读取本地简历失败 fileUrl={}", fileUrl, e);
            return "";
        }
    }

    public void clearCurrent(String userId) {
        CoResume current = getCurrent(userId);
        if (current != null) {
            current.setIsCurrent(0);
            current.setUpdateTime(new Date());
            updateById(current);
        }
    }
}
