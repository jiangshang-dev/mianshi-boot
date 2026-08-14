package org.jeecg.modules.convert.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.convert.entity.CdConvertTask;
import org.jeecg.modules.convert.service.impl.CdConvertServiceImpl;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Tag(name = "导入导出")
@RestController
@RequestMapping("/convert")
public class CdConvertController {

    @Resource
    private CdConvertServiceImpl convertService;

    @Operation(summary = "导入为在线文档")
    @PostMapping("/import")
    public Result<CdConvertTask> importFile(@RequestParam("file") MultipartFile file,
                                            @RequestParam(defaultValue = "0") String userId,
                                            @RequestParam(required = false) String spaceId,
                                            @RequestParam(required = false) String parentId) {
        return Result.OK(convertService.createImportTask(userId, spaceId, parentId, file));
    }

    @Operation(summary = "导出文档")
    @PostMapping("/export")
    public Result<CdConvertTask> export(@RequestParam String nodeId,
                                        @RequestParam(defaultValue = "docx") String targetFormat,
                                        @RequestParam(defaultValue = "0") String userId,
                                        @RequestBody(required = false) Map<String, String> body) {
        String md = body == null ? "" : body.getOrDefault("markdown", "");
        return Result.OK(convertService.createExportTask(userId, nodeId, md, targetFormat));
    }

    @Operation(summary = "任务详情")
    @GetMapping("/task/{id}")
    public Result<CdConvertTask> task(@PathVariable String id) {
        return Result.OK(convertService.get(id));
    }

    @Operation(summary = "导入结果预览(Markdown)")
    @GetMapping("/task/{id}/preview")
    public Result<Map<String, Object>> preview(@PathVariable String id) {
        return Result.OK(convertService.previewMarkdown(id));
    }
}
