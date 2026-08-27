package org.jeecg.modules.mianshi.collect;

import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;

/** 知识库 / 上传文件：识别类型并抽出 PDF、Word、Markdown 正文。扫描件 PDF 不走 Tika。 */
public final class MaterialParser {

    private static final Logger log = LoggerFactory.getLogger(MaterialParser.class);
    private static final int MAX_LEN = 80000;
    private static final int JPEG_MAX_WIDTH = 1280;
    private static final float JPEG_QUALITY = 0.72f;

    private MaterialParser() {
    }

    public static String fileNameOf(String url) {
        String path = StringUtils.substringBefore(StringUtils.defaultString(url), "?");
        path = path.replace('\\', '/');
        int slash = path.lastIndexOf('/');
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    public static String fileTypeOf(String fileName, String url) {
        String name = StringUtils.defaultIfBlank(fileName, fileNameOf(url)).toLowerCase(Locale.ROOT);
        if (isImage(name)) {
            return "image";
        }
        if (name.endsWith(".pdf")) {
            return "pdf";
        }
        if (name.endsWith(".doc") || name.endsWith(".docx")) {
            return "doc";
        }
        if (name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".markdown")) {
            return "txt";
        }
        return "file";
    }

    public static boolean isImage(String name) {
        String n = StringUtils.defaultString(name).toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".webp") || n.endsWith(".bmp");
    }

    public static String imageMime(String name) {
        String n = StringUtils.defaultString(name).toLowerCase(Locale.ROOT);
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".gif")) {
            return "image/gif";
        }
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    /** Word / txt 用 Tika。PDF 不要走这里，扫描件会把每页图解一遍，容易卡死。 */
    public static String extractText(String fileName, byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }
        String name = StringUtils.defaultString(fileName).toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf") || looksLikePdf(name, data)) {
            return "";
        }
        try {
            if (name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".markdown")) {
                return clip(new String(data, StandardCharsets.UTF_8));
            }
            Tika tika = new Tika();
            tika.setMaxStringLength(MAX_LEN);
            return clip(tika.parseToString(new ByteArrayInputStream(data)));
        } catch (Exception e) {
            log.warn("抽出正文失败 file={} len={} msg={}", fileName, data.length, e.getMessage());
            return "";
        }
    }

    public static boolean looksLikePdf(String fileName, byte[] data) {
        String name = StringUtils.defaultString(fileName).toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf")) {
            return true;
        }
        return data != null && data.length > 4
                && data[0] == '%' && data[1] == 'P' && data[2] == 'D' && data[3] == 'F';
    }

    public static OpenPdf openPdf(byte[] data) throws Exception {
        return new OpenPdf(Loader.loadPDF(data));
    }

    public static final class OpenPdf implements AutoCloseable {
        private final PDDocument doc;
        private final PDFRenderer renderer;

        private OpenPdf(PDDocument doc) {
            this.doc = doc;
            this.renderer = new PDFRenderer(doc);
        }

        public int pageCount() {
            return doc.getNumberOfPages();
        }

        /** 只抽前 3 页文字，用来判断是不是扫描件，不会解整本图。 */
        public String sampleText() {
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                stripper.setStartPage(1);
                stripper.setEndPage(Math.min(3, Math.max(1, pageCount())));
                return StringUtils.defaultString(stripper.getText(doc)).trim();
            } catch (Exception e) {
                log.warn("PDF 抽文字失败: {}", e.getMessage());
                return "";
            }
        }

        public String fullText() {
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                return clip(stripper.getText(doc));
            } catch (Exception e) {
                log.warn("PDF 全文失败: {}", e.getMessage());
                return sampleText();
            }
        }

        public boolean scanned() {
            return StringUtils.length(sampleText()) < 80;
        }

        /** 优先用页面里已经嵌好的扫描图，没有再渲页。输出压缩 JPEG。 */
        public byte[] pageJpeg(int pageIndex) {
            long t0 = System.currentTimeMillis();
            try {
                BufferedImage image = embeddedImage(doc.getPage(pageIndex));
                if (image == null) {
                    image = renderer.renderImageWithDPI(pageIndex, 110);
                }
                byte[] jpeg = toJpeg(downscale(image));
                log.info("PDF 第{}页转 JPEG {} bytes，{} ms", pageIndex + 1, jpeg.length, System.currentTimeMillis() - t0);
                return jpeg;
            } catch (Exception e) {
                log.warn("PDF 第{}页转图失败: {}", pageIndex + 1, e.getMessage());
                return new byte[0];
            }
        }

        @Override
        public void close() {
            try {
                doc.close();
            } catch (Exception ignore) {
                // ignore
            }
        }
    }

    private static BufferedImage embeddedImage(PDPage page) {
        try {
            PDResources resources = page.getResources();
            if (resources == null) {
                return null;
            }
            BufferedImage best = null;
            long bestPixels = 0;
            for (COSName name : resources.getXObjectNames()) {
                PDXObject obj = resources.getXObject(name);
                if (obj instanceof PDImageXObject img) {
                    BufferedImage bi = img.getImage();
                    if (bi == null) {
                        continue;
                    }
                    long pixels = (long) bi.getWidth() * bi.getHeight();
                    if (pixels > bestPixels) {
                        bestPixels = pixels;
                        best = bi;
                    }
                }
            }
            return bestPixels >= 80_000 ? best : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static BufferedImage downscale(BufferedImage src) {
        if (src == null || src.getWidth() <= JPEG_MAX_WIDTH) {
            return src;
        }
        int w = JPEG_MAX_WIDTH;
        int h = Math.max(1, (int) (src.getHeight() * (w / (double) src.getWidth())));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static byte[] toJpeg(BufferedImage src) throws Exception {
        BufferedImage rgb = src;
        if (src.getType() != BufferedImage.TYPE_INT_RGB) {
            rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g.drawImage(src, 0, 0, null);
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            ImageIO.write(rgb, "jpg", out);
            return out.toByteArray();
        }
        ImageWriter writer = writers.next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
        }
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    private static String clip(String text) {
        String normalized = StringUtils.defaultString(text).replace("\r\n", "\n").trim();
        if (normalized.length() > MAX_LEN) {
            return normalized.substring(0, MAX_LEN) + "…";
        }
        return normalized;
    }
}
