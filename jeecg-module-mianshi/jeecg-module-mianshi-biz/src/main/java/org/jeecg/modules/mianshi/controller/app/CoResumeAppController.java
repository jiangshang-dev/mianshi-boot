package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.constant.CommonConstant;
import org.jeecg.common.util.CommonUtils;
import org.jeecg.common.util.filter.SsrfFileTypeFilter;
import org.jeecg.modules.mianshi.entity.CoResume;
import org.jeecg.modules.mianshi.service.CoResumeService;
import org.jeecg.modules.mianshi.service.ResumeTextExtractor;
import org.jeecg.modules.mianshi.vo.AppResumeSaveRequest;
import org.jeecg.modules.mianshi.vo.AppResumeVo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * App 全局简历：与「我的」页同一份，模拟面试只读这份。
 * 文件走 Jeecg 统一上传（本地 / 阿里云 OSS），不另写存储。
 */
@Slf4j
@RestController
@RequestMapping("/api/resume")
@RequiredArgsConstructor
public class CoResumeAppController {

    private static final String BIZ_PATH = "resume";

    private final CoResumeService resumeService;

    @Value("${jeecg.path.upload}")
    private String uploadpath;

    @Value("${jeecg.uploadType}")
    private String uploadType;

    @AutoLog(value = "App当前简历")

    @Operation(summary = "当前简历")
    @GetMapping("/current")
    public Result<AppResumeVo> current(@RequestParam String userId) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("userId 不能为空");
        }
        CoResume resume = resumeService.ensureParsed(userId);
        if (resume == null) {
            return Result.OK(null);
        }
        return Result.OK(toVo(resume));
    }

    /**
     * 上传真实文件：内部调用 {@link CommonUtils#upload} / {@link CommonUtils#uploadLocal}。
     */
    @AutoLog(value = "App上传简历文件")
    @Operation(summary = "上传简历文件")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<AppResumeVo> upload(@RequestParam String userId, @RequestParam("file") MultipartFile file) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("userId 不能为空");
        }
        if (file == null || file.isEmpty()) {
            return Result.error("请选择简历文件");
        }
        try {
            SsrfFileTypeFilter.checkUploadFileType(file, BIZ_PATH);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }

        String text = ResumeTextExtractor.extract(file);
        String savePath;
        try {
            if (CommonConstant.UPLOAD_TYPE_LOCAL.equals(uploadType)) {
                savePath = CommonUtils.uploadLocal(file, BIZ_PATH, uploadpath);
            } else {
                savePath = CommonUtils.upload(file, BIZ_PATH, uploadType);
            }
        } catch (Exception e) {
            log.error("简历文件上传失败 userId={}", userId, e);
            return Result.error("文件上传失败");
        }
        if (StringUtils.isBlank(savePath)) {
            return Result.error("文件上传失败");
        }

        String fileName = CommonUtils.getFileName(file.getOriginalFilename());
        CoResume saved = resumeService.upsertCurrent(
                userId,
                fileName,
                file.getSize(),
                file.getContentType(),
                ResumeTextExtractor.preview(text),
                text,
                savePath
        );
        if (!ResumeTextExtractor.parsed(saved.getTextContent())) {
            saved = resumeService.ensureParsed(userId);
        }
        if (saved == null || !ResumeTextExtractor.parsed(saved.getTextContent())) {
            return Result.OK(ResumeTextExtractor.UNPARSED_MESSAGE, toVo(saved == null ? new CoResume() : saved));
        }
        return Result.OK(toVo(saved));
    }

    @AutoLog(value = "App保存当前简历")

    @Operation(summary = "保存当前简历")
    @PostMapping("/current")
    public Result<AppResumeVo> save(@RequestBody AppResumeSaveRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId())) {
            return Result.error("userId 不能为空");
        }
        CoResume saved = resumeService.upsertCurrent(
                req.getUserId(),
                req.getFileName(),
                req.getFileSize(),
                req.getMimeType(),
                req.getTextPreview(),
                req.getTextContent()
        );
        return Result.OK(toVo(saved));
    }

    @AutoLog(value = "App清除当前简历")

    @Operation(summary = "清除当前简历")
    @PostMapping("/clear")
    public Result<String> clear(@RequestBody AppResumeSaveRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId())) {
            return Result.error("userId 不能为空");
        }
        resumeService.clearCurrent(req.getUserId());
        return Result.OK("ok");
    }

    private static AppResumeVo toVo(CoResume resume) {
        AppResumeVo vo = new AppResumeVo();
        vo.setId(resume.getId());
        vo.setFileName(resume.getFileName());
        vo.setFileUrl(resume.getFileUrl());
        vo.setFileSize(resume.getFileSize());
        vo.setMimeType(resume.getMimeType());
        vo.setTextPreview(resume.getTextPreview());
        vo.setTextContent(resume.getTextContent());
        vo.setParseStatus(resume.getParseStatus());
        return vo;
    }
}
