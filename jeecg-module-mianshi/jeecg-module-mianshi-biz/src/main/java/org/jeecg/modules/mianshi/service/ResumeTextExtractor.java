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

/**
 * 从已上传的简历文件中抽出纯文本，供模拟面试注入。
 */
@Slf4j
public final class ResumeTextExtractor {

    private static final int MAX_LEN = 20000;
    private static final int PREVIEW_LEN = 2000;

    private ResumeTextExtractor() {
    }

    public static String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "";
        }
        String name = StringUtils.defaultString(file.getOriginalFilename()).toLowerCase();
        try {
            if (name.endsWith(".txt") || name.endsWith(".md")) {
                return clip(new String(file.getBytes(), StandardCharsets.UTF_8));
            }
            if (name.endsWith(".pdf")) {
                return clip(extractPdf(file));
            }
            if (name.endsWith(".docx")) {
                return clip(extractDocx(file));
            }
            if (name.endsWith(".doc")) {
                return clip(extractDoc(file));
            }
        } catch (Exception e) {
            log.warn("简历正文解析失败 file={} msg={}", name, e.getMessage());
        }
        return "";
    }

    public static String preview(String text) {
        String normalized = StringUtils.defaultString(text).trim();
        if (normalized.length() <= PREVIEW_LEN) {
            return normalized;
        }
        return normalized.substring(0, PREVIEW_LEN) + "…";
    }

    public static boolean parsed(String text) {
        return StringUtils.isNotBlank(text) && text.length() >= 20 && !text.contains("服务端将解析");
    }

    private static String extractPdf(MultipartFile file) throws Exception {
        Tika tika = new Tika();
        tika.setMaxStringLength(MAX_LEN);
        try (InputStream in = file.getInputStream()) {
            return StringUtils.defaultString(tika.parseToString(in));
        }
    }

    private static String extractDocx(MultipartFile file) throws Exception {
        try (InputStream in = file.getInputStream(); XWPFDocument doc = new XWPFDocument(in)) {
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

    private static String extractDoc(MultipartFile file) throws Exception {
        try (InputStream in = file.getInputStream();
             HWPFDocument document = new HWPFDocument(in);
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
