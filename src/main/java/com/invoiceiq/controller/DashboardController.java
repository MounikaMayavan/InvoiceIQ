package com.invoiceiq.controller;

import com.invoiceiq.dto.DashboardDTO;
import com.invoiceiq.service.InvoiceService;
import com.invoiceiq.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard")
public class DashboardController {

    private final InvoiceService invoiceService;
    private final ReportService reportService;

    @GetMapping
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<DashboardDTO> getDashboard(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(invoiceService.getDashboard(user.getUsername()));
    }

    @GetMapping("/report/pdf")
    @Operation(summary = "Download invoice report as PDF")
    public ResponseEntity<byte[]> downloadPdf(@AuthenticationPrincipal UserDetails user) throws Exception {
        byte[] pdf = reportService.generatePdfReport(user.getUsername());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/report/excel")
    @Operation(summary = "Download invoice report as Excel")
    public ResponseEntity<byte[]> downloadExcel(@AuthenticationPrincipal UserDetails user) throws Exception {
        byte[] excel = reportService.generateExcelReport(user.getUsername());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-report.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }
}
