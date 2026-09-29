package org.jeecg.modules.mianshi.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 从已上传的简历文件中抽出纯文本，供模拟面试和 AI 辅助面试注入。
 */
@Slf4j
public final class ResumeTextExtractor {

    public static final String UNPARSED_MESSAGE = "没有解析出简历正文。请上传可选中文字的 PDF 或 Word，扫描件暂不支持。";

    private static final int MAX_LEN = 20000;
    private static final int PREVIEW_LEN = 2000;

    private ResumeTextExtractor() {
    }

    public static String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "";
        }
        String name = StringUtils.defaultString(file.getOriginalFilename()).toLowerCase();
        try (InputStream in = file.getInputStream()) {
            return extract(in, name);
        } catch (Throwable e) {
            log.warn("简历正文解析失败 file={}", name, e);
            return "";
        }
    }

    public static String extract(Path file, String fileName) {
        if (file == null || !Files.isRegularFile(file)) {
            return "";
        }
        String name = StringUtils.defaultIfBlank(fileName, file.getFileName().toString()).toLowerCase();
        try (InputStream in = Files.newInputStream(file)) {
            return extract(in, name);
        } catch (Throwable e) {
            log.warn("简历正文解析失败 file={}", name, e);
            return "";
        }
    }

    public static String preview(String text) {
        String normalized = StringUtils.defaultString(text).trim();
        if (normalized.length() <= PREVIEW_LEN) {
            return normalized;
        }
        return normalized.substring(0, PREVIEW_LEN) + "…";
    }

    public static boolean parsed(String text) {
        String normalized = StringUtils.trimToEmpty(text);
        return normalized.length() >= 20 && !placeholder(normalized);
    }

    public static boolean placeholder(String text) {
        String normalized = StringUtils.defaultString(text);
        return normalized.contains("服务端将解析")
                || normalized.contains("未能抽出正文")
                || normalized.contains("没有解析出简历正文")
                || normalized.contains("未能解析出正文")
                || normalized.contains("扫描件");
    }

    private static String extract(InputStream in, String name) throws Exception {
        if (name.endsWith(".txt") || name.endsWith(".md")) {
            return clip(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        if (name.endsWith(".pdf")) {
            return clip(extractPdf(in));
        }
        if (name.endsWith(".docx")) {
            return clip(extractDocx(in));
        }
        if (name.endsWith(".doc")) {
            return clip(extractDoc(in));
        }
        return "";
    }

    private static String extractPdf(InputStream in) throws Exception {
        Tika tika = new Tika();
        tika.setMaxStringLength(MAX_LEN);
        return StringUtils.defaultString(tika.parseToString(in));
    }

    private static String extractDocx(InputStream in) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(in)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph paragraph : doc.getParagraphs()) {
                if (StringUtils.isNotBlank(paragraph.getText())) {
                    sb.append(paragraph.getText()).append('\n');
                }
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        if (StringUtils.isNotBlank(cell.getText())) {
                            sb.append(cell.getText()).append('\t');
                        }
                    }
                    sb.append('\n');
                }
            }
            return sb.toString();
        }
    }

    private static String extractDoc(InputStream in) throws Exception {
        try (HWPFDocument document = new HWPFDocument(in);
             WordExtractor extractor = new WordExtractor(document)) {
            return StringUtils.defaultString(extractor.getText());
        }
    }

    private static String clip(String text) {
        String normalized = StringUtils.defaultString(text).replace("\r\n", "\n").trim();
        if (normalized.length() > MAX_LEN) {
            return normalized.substring(0, MAX_LEN) + "…";
        }
        return normalized;
    }
}
