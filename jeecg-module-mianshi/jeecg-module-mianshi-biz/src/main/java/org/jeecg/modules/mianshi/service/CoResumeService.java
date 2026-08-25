package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoResume;
import org.jeecg.modules.mianshi.mapper.CoResumeMapper;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class CoResumeService extends ServiceImpl<CoResumeMapper, CoResume> {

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
        current.setTextPreview(preview);
        String content = StringUtils.isNotBlank(textContent) ? textContent : textPreview;
        current.setTextContent(content);
        boolean parsed = ResumeTextExtractor.parsed(content);
        current.setParseStatus(parsed ? "done" : "pending");
        if (parsed) {
            current.setParseError(null);
        } else if (StringUtils.isBlank(content)) {
            current.setParseError("未能解析出正文");
            if (StringUtils.isBlank(preview)) {
                current.setTextPreview("文件已上传到云端，但未能抽出正文。扫描件 PDF 暂不支持。");
            }
        } else {
            current.setParseError(null);
        }
        current.setUpdateTime(now);
        saveOrUpdate(current);
        return current;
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
