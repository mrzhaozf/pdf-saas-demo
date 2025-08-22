package com.example.pdfsaas.controller;

import com.example.pdfsaas.service.PdfRenderService;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api")
public class GenerateController {
    private final PdfRenderService pdfRenderService;

    public GenerateController(PdfRenderService pdfRenderService) {
        this.pdfRenderService = pdfRenderService;
    }

    /**
     * POST /api/generate
     * multipart/form-data:
     *  - template: HTML template file with {{field}} placeholders
     *  - data: CSV file (first row header names match placeholders)
     *  - fileNameField (optional): CSV field name to use as each PDF's filename
     */
    @PostMapping(value = "/generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generateZip(
            @RequestPart("template") MultipartFile templateFile,
            @RequestPart("data") MultipartFile dataCsv,
            @RequestParam(value = "fileNameField", required = false) String fileNameField
    ) throws IOException {
        String template = new String(templateFile.getBytes(), StandardCharsets.UTF_8);

        List<Map<String, String>> rows = parseCsv(dataCsv);
        byte[] zipBytes = buildZipFromRows(template, rows, fileNameField);

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.attachment().filename("pdf-batch-" + ts + ".zip").build());
        return ResponseEntity.ok().headers(headers).body(zipBytes);
    }

    /** Return a single PDF when only one row provided. */
    @PostMapping(value = "/generate-single", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generateSingle(
            @RequestPart("template") MultipartFile templateFile,
            @RequestPart("data") MultipartFile dataCsv,
            @RequestParam(value = "fileName", required = false) String fileName
    ) throws IOException {
        String template = new String(templateFile.getBytes(), StandardCharsets.UTF_8);
        List<Map<String, String>> rows = parseCsv(dataCsv);
        if (rows.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Map<String, String> row = rows.get(0);
        byte[] pdf = pdfRenderService.renderHtmlToPdf(template, row);

        String name = (fileName != null && !fileName.isBlank()) ? fileName : "document";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(name + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }

    private List<Map<String, String>> parseCsv(MultipartFile file) throws IOException {
        try (Reader in = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(in);
            List<Map<String, String>> rows = new ArrayList<>();
            for (CSVRecord r : parser) {
                Map<String, String> map = new LinkedHashMap<>();
                for (String h : parser.getHeaderMap().keySet()) {
                    map.put(h, r.get(h));
                }
                rows.add(map);
            }
            return rows;
        }
    }

    private byte[] buildZipFromRows(String template, List<Map<String, String>> rows, String fileNameField) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(); ZipOutputStream zos = new ZipOutputStream(baos)) {
            int idx = 1;
            for (Map<String, String> row : rows) {
                byte[] pdf = pdfRenderService.renderHtmlToPdf(template, row);
                String base = (fileNameField != null && row.containsKey(fileNameField) && row.get(fileNameField) != null && !row.get(fileNameField).isBlank())
                        ? sanitize(row.get(fileNameField))
                        : String.format("doc-%03d", idx);
                ZipEntry entry = new ZipEntry(base + ".pdf");
                zos.putNextEntry(entry);
                zos.write(pdf);
                zos.closeEntry();
                idx++;
            }
            zos.finish();
            return baos.toByteArray();
        }
    }

    private String sanitize(String s) {
        return s.replaceAll("[^a-zA-Z0-9._\u4e00-\u9fa5-]", "_");
    }
}
