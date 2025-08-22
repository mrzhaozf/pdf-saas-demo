package com.example.pdfsaas.controller;

import com.example.pdfsaas.service.PdfRenderService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/pdf")
public class PdfController {

    @Autowired
    private PdfRenderService pdfRenderService;

    @GetMapping("/invoice")
    public void generateInvoice(HttpServletResponse response) throws Exception {
        // 这里可以从数据库或请求参数获取
        Map<String, Object> data = Map.of(
                "customer", "张三公司",
                "amount", "8500",
                "date", "2025-08-02"
        );

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=invoice.pdf");

        pdfRenderService.renderInvoiceToPdf(data, response.getOutputStream());
    }
}
