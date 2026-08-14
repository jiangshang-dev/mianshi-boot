package org.jeecg.modules.convert.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.convert.entity.CdConvertTask;
import org.jeecg.modules.convert.mapper.CdConvertTaskMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 导入导出任务：解析 PDF/Word/Excel 为 Markdown/纯文本，结果写入任务表与本地临时目录。
 * 正式环境应上传 OSS（jeecg.uploadType），此处保留可运行骨架。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CdConvertServiceImpl {

    private final CdConvertTaskMapper taskMapper;
    private final StringRedisTemplate redisTemplate;

    public CdConvertTask createImportTask(String userId, String spaceId, String parentId, MultipartFile file) {
        String name = file.getOriginalFilename();
        String ext = FileUtil.extName(name);
        if (!List.of("pdf", "docx", "doc", "pptx", "ppt", "xlsx", "xls").contains(StrUtil.blankToDefault(ext, "").toLowerCase())) {
            throw new JeecgBootException("仅支持 pdf/word/ppt/excel");
        }
        CdConvertTask task = new CdConvertTask();
        task.setUserId(userId);
        task.setSpaceId(spaceId);
        task.setParentId(StrUtil.blankToDefault(parentId, "0"));
        task.setTaskType("import");
        task.setSourceFormat(ext.toLowerCase());
        task.setTargetFormat("doc");
        task.setFileName(name);
        task.setStatus("pending");
        task.setProgress(0);
        task.setCreateTime(new Date());
        taskMapper.insert(task);
        try {
            byte[] bytes = file.getBytes();
            parseAsync(task.getId(), ext.toLowerCase(), bytes);
        } catch (Exception e) {
            fail(task.getId(), e.getMessage());
        }
        return task;
    }

    public CdConvertTask createExportTask(String userId, String nodeId, String markdown, String targetFormat) {
        CdConvertTask task = new CdConvertTask();
        task.setUserId(userId);
        task.setNodeId(nodeId);
        task.setTaskType("export");
        task.setSourceFormat("doc");
        task.setTargetFormat(StrUtil.blankToDefault(targetFormat, "docx"));
        task.setFileName("export." + task.getTargetFormat());
        task.setStatus("pending");
        task.setProgress(0);
        task.setCreateTime(new Date());
        taskMapper.insert(task);
        exportAsync(task.getId(), markdown, task.getTargetFormat());
        return task;
    }

    @Async
    public void parseAsync(String taskId, String ext, byte[] bytes) {
        update(taskId, "running", 10, null, null);
        try {
            String markdown;
            if ("pdf".equals(ext)) {
                markdown = pdfToMd(bytes);
            } else if ("docx".equals(ext) || "doc".equals(ext)) {
                markdown = docxToMd(bytes);
            } else if ("xlsx".equals(ext) || "xls".equals(ext)) {
                markdown = xlsxToMd(bytes);
            } else {
                // ppt 一期：落任务，提示后续接 POI XSLF
                markdown = "# 导入幻灯片\n\n> PPT 解析将在后续版本完善，请先用 Word/PDF/Excel。\n";
            }
            String path = "/tmp/cd-convert/" + taskId + ".md";
            FileUtil.writeString(markdown, path, StandardCharsets.UTF_8);
            update(taskId, "success", 100, path, null);
            redisTemplate.opsForValue().set("cd:convert:" + taskId, "100", 1, TimeUnit.DAYS);
        } catch (Exception e) {
            log.error("导入失败 task={}", taskId, e);
            fail(taskId, e.getMessage());
        }
    }

    @Async
    public void exportAsync(String taskId, String markdown, String format) {
        update(taskId, "running", 20, null, null);
        try {
            String path = "/tmp/cd-convert/" + taskId + "." + format;
            FileUtil.mkdir("/tmp/cd-convert");
            if ("pdf".equalsIgnoreCase(format)) {
                // 简化：先落 md，正式可用 openhtmltopdf
                FileUtil.writeString(StrUtil.blankToDefault(markdown, ""), path.replace(".pdf", ".md"), StandardCharsets.UTF_8);
                path = path.replace(".pdf", ".md");
            } else if ("xlsx".equalsIgnoreCase(format)) {
                try (Workbook wb = new XSSFWorkbook()) {
                    Sheet sheet = wb.createSheet("Sheet1");
                    String[] lines = StrUtil.blankToDefault(markdown, "").split("\n");
                    for (int i = 0; i < lines.length; i++) {
                        Row row = sheet.createRow(i);
                        Cell cell = row.createCell(0);
                        cell.setCellValue(lines[i]);
                    }
                    try (var out = FileUtil.getOutputStream(path)) {
                        wb.write(out);
                    }
                }
            } else {
                // docx
                try (XWPFDocument doc = new XWPFDocument()) {
                    for (String line : StrUtil.blankToDefault(markdown, "").split("\n")) {
                        XWPFParagraph p = doc.createParagraph();
                        p.createRun().setText(line);
                    }
                    try (var out = FileUtil.getOutputStream(path)) {
                        doc.write(out);
                    }
                }
            }
            update(taskId, "success", 100, path, null);
        } catch (Exception e) {
            fail(taskId, e.getMessage());
        }
    }

    public CdConvertTask get(String id) {
        return taskMapper.selectById(id);
    }

    public IPage<CdConvertTask> page(String userId, Integer pageNo, Integer pageSize) {
        return taskMapper.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<CdConvertTask>()
                        .eq(StrUtil.isNotBlank(userId), CdConvertTask::getUserId, userId)
                        .orderByDesc(CdConvertTask::getCreateTime));
    }

    public Map<String, Object> previewMarkdown(String taskId) {
        CdConvertTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new JeecgBootException("任务不存在");
        }
        Map<String, Object> map = new HashMap<>();
        map.put("task", task);
        if (StrUtil.isNotBlank(task.getResultUrl()) && FileUtil.exist(task.getResultUrl())) {
            map.put("markdown", FileUtil.readString(task.getResultUrl(), StandardCharsets.UTF_8));
        }
        return map;
    }

    private String pdfToMd(byte[] bytes) throws Exception {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return "# 导入 PDF\n\n" + stripper.getText(doc);
        }
    }

    private String docxToMd(byte[] bytes) throws Exception {
        try (InputStream in = new java.io.ByteArrayInputStream(bytes); XWPFDocument doc = new XWPFDocument(in)) {
            StringBuilder sb = new StringBuilder("# 导入 Word\n\n");
            for (XWPFParagraph p : doc.getParagraphs()) {
                sb.append(p.getText()).append("\n\n");
            }
            return sb.toString();
        }
    }

    private String xlsxToMd(byte[] bytes) throws Exception {
        try (InputStream in = new java.io.ByteArrayInputStream(bytes); Workbook wb = new XSSFWorkbook(in)) {
            StringBuilder sb = new StringBuilder("# 导入 Excel\n\n");
            Sheet sheet = wb.getSheetAt(0);
            List<String> header = new ArrayList<>();
            Row first = sheet.getRow(0);
            if (first != null) {
                first.forEach(c -> header.add(c.toString()));
                sb.append("| ").append(String.join(" | ", header)).append(" |\n");
                sb.append("| ").append(header.stream().map(h -> "---").reduce((a, b) -> a + " | " + b).orElse("---")).append(" |\n");
            }
            for (int i = 1; i <= sheet.getLastRowNum() && i < 200; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                List<String> cells = new ArrayList<>();
                for (int j = 0; j < header.size(); j++) {
                    Cell cell = row.getCell(j);
                    cells.add(cell == null ? "" : cell.toString());
                }
                sb.append("| ").append(String.join(" | ", cells)).append(" |\n");
            }
            return sb.toString();
        }
    }

    private void update(String id, String status, int progress, String resultUrl, String err) {
        CdConvertTask t = taskMapper.selectById(id);
        if (t == null) return;
        t.setStatus(status);
        t.setProgress(progress);
        if (resultUrl != null) t.setResultUrl(resultUrl);
        if (err != null) t.setErrorMsg(err);
        t.setUpdateTime(new Date());
        taskMapper.updateById(t);
        redisTemplate.opsForValue().set("cd:convert:" + id, String.valueOf(progress), 1, TimeUnit.DAYS);
    }

    private void fail(String id, String msg) {
        update(id, "fail", 100, null, msg);
    }
}
