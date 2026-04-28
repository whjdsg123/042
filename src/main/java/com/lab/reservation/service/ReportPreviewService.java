package com.lab.reservation.service;

import com.lab.reservation.entity.Report;
import com.lab.reservation.repository.ReportRepository;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.converter.WordToHtmlConverter;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.w3c.dom.DocumentFragment;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSSerializer;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReportPreviewService {

    private static final Logger logger = LoggerFactory.getLogger(ReportPreviewService.class);

    @Autowired
    private ReportRepository reportRepository;

    @Value("${file.upload.path}")
    private String uploadPath;

    public PreviewResult getPreview(Long reportId) throws Exception {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("报告不存在"));

        if (report.getFileUrl() == null || report.getFileUrl().isEmpty()) {
            if (report.getContent() != null && !report.getContent().isEmpty()) {
                return new PreviewResult(
                        "text/html",
                        buildHtmlFromContent(report.getTitle(), report.getContent())
                );
            }
            throw new RuntimeException("报告无文件或内容");
        }

        Path filePath = Paths.get(uploadPath, report.getFileUrl());
        if (!Files.exists(filePath)) {
            throw new RuntimeException("报告文件不存在");
        }

        String fileName = report.getFileName();
        String extension = getFileExtension(fileName);

        if (isImageExtension(extension)) {
            return previewImage(filePath, extension);
        } else if (isPdfExtension(extension)) {
            return previewPdf(filePath);
        } else if (isWordExtension(extension)) {
            return previewWord(filePath, extension, report.getTitle());
        } else if (isTextExtension(extension)) {
            return previewText(filePath);
        } else {
            return new PreviewResult("text/html",
                    buildUnsupportedFileHtml(fileName, extension));
        }
    }

    public Resource getFileForDownload(Long reportId) throws Exception {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("报告不存在"));

        if (report.getFileUrl() == null || report.getFileUrl().isEmpty()) {
            throw new RuntimeException("报告无文件");
        }

        Path filePath = Paths.get(uploadPath, report.getFileUrl());
        if (!Files.exists(filePath)) {
            throw new RuntimeException("报告文件不存在");
        }

        byte[] fileContent = Files.readAllBytes(filePath);
        return new ByteArrayResource(fileContent);
    }

    private PreviewResult previewImage(Path filePath, String extension) throws IOException {
        String mediaType = getImageMediaType(extension);
        byte[] content = Files.readAllBytes(filePath);
        return new PreviewResult(mediaType, content);
    }

    private PreviewResult previewPdf(Path filePath) throws IOException {
        byte[] content = Files.readAllBytes(filePath);
        return new PreviewResult(MediaType.APPLICATION_PDF_VALUE, content);
    }

    private PreviewResult previewWord(Path filePath, String extension, String title) throws Exception {
        String htmlContent;

        if (extension.equalsIgnoreCase("doc")) {
            htmlContent = convertDocToHtml(filePath);
        } else {
            htmlContent = convertDocxToHtml(filePath, title);
        }

        return new PreviewResult("text/html",
                wrapInHtmlTemplate(title, htmlContent));
    }

    private PreviewResult previewText(Path filePath) throws IOException {
        String content = new String(Files.readAllBytes(filePath), "UTF-8");
        String html = buildTextPreviewHtml(content);
        return new PreviewResult("text/html", html);
    }

    private String convertDocToHtml(Path filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath.toFile());
             HWPFDocument document = new HWPFDocument(fis)) {

            Range range = document.getRange();
            String text = range.text();
            StringBuilder html = new StringBuilder();
            html.append("<div class=\"word-content\">");

            String[] paragraphs = text.split("\\r\\n|\\n|\\r");
            for (String para : paragraphs) {
                if (para != null && !para.trim().isEmpty()) {
                    html.append("<p>").append(para).append("</p>");
                }
            }

            html.append("</div>");
            return html.toString();
        }
    }

    private String convertDocxToHtml(Path filePath, String title) throws IOException {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"word-content\">");

        try (FileInputStream fis = new FileInputStream(filePath.toFile());
             XWPFDocument document = new XWPFDocument(fis)) {

            List<XWPFParagraph> paragraphs = document.getParagraphs();
            for (XWPFParagraph para : paragraphs) {
                String style = para.getStyle();
                String text = para.getText();

                if (text == null || text.isEmpty()) {
                    html.append("<br>");
                    continue;
                }

                String tag = "p";
                String classAttr = "";

                if (style != null) {
                    if (style.startsWith("Heading")) {
                        int level = Integer.parseInt(style.replace("Heading", ""));
                        tag = "h" + level;
                        classAttr = " class=\"heading\"";
                    }
                }

                html.append("<").append(tag).append(classAttr).append(">");

                for (XWPFRun run : para.getRuns()) {
                    String runText = run.getText(0);
                    if (runText != null) {
                        if (run.isBold()) {
                            html.append("<strong>").append(runText).append("</strong>");
                        } else if (run.isItalic()) {
                            html.append("<em>").append(runText).append("</em>");
                        } else if (run.getUnderline() != null && !run.getUnderline().name().equals("NONE")) {
                            html.append("<u>").append(runText).append("</u>");
                        } else {
                            html.append(runText);
                        }
                    }
                }

                html.append("</").append(tag).append(">");
            }

            List<XWPFTable> tables = document.getTables();
            for (XWPFTable table : tables) {
                html.append("<table class=\"word-table\" border=\"1\" cellpadding=\"5\" cellspacing=\"0\">");

                List<XWPFTableRow> rows = table.getRows();
                for (XWPFTableRow row : rows) {
                    html.append("<tr>");

                    List<XWPFTableCell> cells = row.getTableCells();
                    for (XWPFTableCell cell : cells) {
                        html.append("<td>");
                        html.append(cell.getText());
                        html.append("</td>");
                    }

                    html.append("</tr>");
                }

                html.append("</table>");
            }
        }

        html.append("</div>");
        return html.toString();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf('.') == -1) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }

    private boolean isImageExtension(String extension) {
        String[] imageExtensions = {"jpg", "jpeg", "png", "gif", "bmp", "webp", "svg"};
        for (String ext : imageExtensions) {
            if (ext.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    private boolean isPdfExtension(String extension) {
        return "pdf".equalsIgnoreCase(extension);
    }

    private boolean isWordExtension(String extension) {
        String[] wordExtensions = {"doc", "docx"};
        for (String ext : wordExtensions) {
            if (ext.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTextExtension(String extension) {
        String[] textExtensions = {"txt", "csv", "html", "htm", "xml", "json", "md"};
        for (String ext : textExtensions) {
            if (ext.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    private String getImageMediaType(String extension) {
        switch (extension.toLowerCase()) {
            case "jpg":
            case "jpeg":
                return MediaType.IMAGE_JPEG_VALUE;
            case "png":
                return MediaType.IMAGE_PNG_VALUE;
            case "gif":
                return MediaType.IMAGE_GIF_VALUE;
            case "svg":
                return "image/svg+xml";
            case "webp":
                return "image/webp";
            default:
                return MediaType.IMAGE_JPEG_VALUE;
        }
    }

    private String buildHtmlFromContent(String title, String content) {
        return wrapInHtmlTemplate(title, "<p>" + content.replace("\n", "</p><p>") + "</p>");
    }

    private String wrapInHtmlTemplate(String title, String content) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<meta charset=\"UTF-8\">" +
                "<title>" + (title != null ? title : "报告预览") + "</title>" +
                "<style>" +
                "body { font-family: 'Microsoft YaHei', Arial, sans-serif; padding: 20px; line-height: 1.6; }" +
                ".word-content { max-width: 800px; margin: 0 auto; }" +
                ".word-table { border-collapse: collapse; width: 100%; margin: 10px 0; }" +
                ".word-table td { border: 1px solid #ddd; padding: 8px; }" +
                "h1, h2, h3, h4, h5, h6 { color: #333; margin-top: 20px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                content +
                "</body>" +
                "</html>";
    }

    private String buildTextPreviewHtml(String content) {
        String escapedContent = escapeHtml(content);
        return wrapInHtmlTemplate("文本预览",
                "<pre style=\"white-space: pre-wrap; word-wrap: break-word; background: #f5f5f5; padding: 15px; border-radius: 4px;\">" +
                        escapedContent +
                        "</pre>");
    }

    private String buildUnsupportedFileHtml(String fileName, String extension) {
        return wrapInHtmlTemplate("不支持的文件类型",
                "<div style=\"text-align: center; padding: 50px;\">" +
                        "<h3>不支持的文件类型</h3>" +
                        "<p>文件名称: " + fileName + "</p>" +
                        "<p>文件类型: ." + extension + "</p>" +
                        "<p>支持的预览格式：PDF、Word(doc/docx)、图片(jpg/png/gif)、文本文件</p>" +
                        "<p>请下载文件后查看。</p>" +
                        "</div>");
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#039;");
    }

    public static class PreviewResult {
        private String mediaType;
        private byte[] content;
        private String htmlContent;

        public PreviewResult(String mediaType, byte[] content) {
            this.mediaType = mediaType;
            this.content = content;
        }

        public PreviewResult(String mediaType, String htmlContent) {
            this.mediaType = mediaType;
            this.htmlContent = htmlContent;
        }

        public String getMediaType() {
            return mediaType;
        }

        public byte[] getContent() {
            return content;
        }

        public String getHtmlContent() {
            return htmlContent;
        }

        public boolean isBinary() {
            return content != null;
        }
    }
}
