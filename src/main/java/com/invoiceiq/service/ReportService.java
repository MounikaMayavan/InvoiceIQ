package com.invoiceiq.service;

import com.invoiceiq.entity.Invoice;
import com.invoiceiq.repository.InvoiceRepository;
import com.invoiceiq.repository.UserRepository;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;

    /**
     * Generates a PDF report of all invoices for the given user.
     */
    public byte[] generatePdfReport(String email) throws DocumentException, IOException {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow().getId();
        List<Invoice> invoices = invoiceRepository.findByUserIdOrderByUploadedAtDesc(userId);

        Document doc = new Document(PageSize.A4.rotate());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(doc, out);
        doc.open();

        // Title
        com.itextpdf.text.Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        doc.add(new Paragraph("InvoiceIQ – Invoice Report", titleFont));
        doc.add(new Paragraph(" "));

        // Table
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        String[] headers = {"#", "Invoice No", "Vendor", "Date", "Total", "Category", "Status"};
        com.itextpdf.text.Font hFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, hFont));
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
            table.addCell(cell);
        }

        com.itextpdf.text.Font rowFont = FontFactory.getFont(FontFactory.HELVETICA, 9);
        int i = 1;
        for (Invoice inv : invoices) {
            table.addCell(new Phrase(String.valueOf(i++), rowFont));
            table.addCell(new Phrase(nvl(inv.getInvoiceNumber()), rowFont));
            table.addCell(new Phrase(nvl(inv.getVendorName()), rowFont));
            table.addCell(new Phrase(inv.getInvoiceDate() != null ? inv.getInvoiceDate().toString() : "-", rowFont));
            table.addCell(new Phrase(inv.getTotalAmount() != null ? inv.getTotalAmount().toPlainString() : "0", rowFont));
            table.addCell(new Phrase(nvl(inv.getCategory()), rowFont));
            table.addCell(new Phrase(nvl(inv.getStatus()), rowFont));
        }
        doc.add(table);
        doc.close();
        return out.toByteArray();
    }

    /**
     * Generates an Excel report of all invoices for the given user.
     */
    public byte[] generateExcelReport(String email) throws IOException {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow().getId();
        List<Invoice> invoices = invoiceRepository.findByUserIdOrderByUploadedAtDesc(userId);

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Invoices");

            // Header row
            Row header = sheet.createRow(0);
            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            String[] cols = {"ID", "Invoice No", "Vendor", "Date", "Subtotal", "Tax", "Total", "Category", "Status", "Confidence"};
            for (int c = 0; c < cols.length; c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(cols[c]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            int rowNum = 1;
            for (Invoice inv : invoices) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(inv.getId());
                row.createCell(1).setCellValue(nvl(inv.getInvoiceNumber()));
                row.createCell(2).setCellValue(nvl(inv.getVendorName()));
                row.createCell(3).setCellValue(inv.getInvoiceDate() != null ? inv.getInvoiceDate().toString() : "");
                row.createCell(4).setCellValue(inv.getSubtotal() != null ? inv.getSubtotal().doubleValue() : 0);
                row.createCell(5).setCellValue(inv.getTaxAmount() != null ? inv.getTaxAmount().doubleValue() : 0);
                row.createCell(6).setCellValue(inv.getTotalAmount() != null ? inv.getTotalAmount().doubleValue() : 0);
                row.createCell(7).setCellValue(nvl(inv.getCategory()));
                row.createCell(8).setCellValue(nvl(inv.getStatus()));
                row.createCell(9).setCellValue(inv.getConfidenceScore() != null ? inv.getConfidenceScore() : 0);
            }
            for (int c = 0; c < cols.length; c++) sheet.autoSizeColumn(c);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private String nvl(String s) { return s != null ? s : "-"; }
}
