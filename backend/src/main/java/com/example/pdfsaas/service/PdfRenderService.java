package com.example.pdfsaas.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.template.Template;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfRenderService {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_\u4e00-\u9fa5-]+)\\s*\\}}", Pattern.MULTILINE);
    @Autowired
    private freemarker.template.Configuration freemarkerConfig;
    /**
     * Replace simple {{field}} placeholders then render HTML to PDF using OpenHTMLtoPDF.
     */
    public byte[] renderHtmlToPdf(String htmlTemplate, Map<String, String> data) {
        String filled = replacePlaceholders(htmlTemplate, data).replace("\uFEFF", "");
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(filled, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("PDF render failed: " + e.getMessage(), e);
        }
    }

    private String replacePlaceholders(String template, Map<String, String> data) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String key = m.group(1);
            String val = data.getOrDefault(key, "");
            // Basic HTML escaping
            val = val.replace("&", "&amp;")
                     .replace("<", "&lt;")
                     .replace(">", "&gt;");
            m.appendReplacement(sb, Matcher.quoteReplacement(val));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * 渲染模板 + 生成 PDF
     *
     * @param data 渲染数据
     * @param outputStream 输出流
     */
    public void renderInvoiceToPdf(Map<String, Object> data, OutputStream outputStream) throws Exception {
        // 1. 渲染 HTML
        Template template = freemarkerConfig.getTemplate("invoice.ftl");
        StringWriter writer = new StringWriter();
        template.process(data, writer);
        String htmlContent = writer.toString();

        // 2. PDF 渲染
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.withHtmlContent(htmlContent, null);
        builder.toStream(outputStream);
        builder.run();
    }
}
