package com.invoiceiq.controller;

import com.invoiceiq.util.InvoiceParser;
import com.invoiceiq.util.OcrService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.*;
import java.util.Map;

@RestController
@RequestMapping("/api/ocr")
@RequiredArgsConstructor
@Tag(name = "OCR Debug")
public class OcrDebugController {

    private final OcrService ocrService;
    private final InvoiceParser invoiceParser;

    @Value("${file.upload-dir}")
    private String uploadDir;

    /**
     * Upload a file and return the raw OCR text + parsed fields.
     * Useful for debugging what Tesseract extracts.
     */
    @PostMapping("/debug")
    @Operation(summary = "Get raw OCR text and parsed fields from an uploaded file")
    public ResponseEntity<Map<String, Object>> debug(@RequestParam("file") MultipartFile file) throws Exception {
        String filename = System.currentTimeMillis() + "_debug_" + file.getOriginalFilename();
        Path dest = Paths.get(uploadDir).resolve(filename);
        Files.createDirectories(dest.getParent());
        file.transferTo(dest.toFile());

        String rawText = ocrService.extractText(dest.toFile());
        var parsed = invoiceParser.parse(rawText);

        // Clean up temp debug file
        Files.deleteIfExists(dest);

        return ResponseEntity.ok(Map.of(
                "rawOcrText", rawText,
                "parsedFields", Map.of(
                        "invoiceNumber", String.valueOf(parsed.getInvoiceNumber()),
                        "vendorName",    String.valueOf(parsed.getVendorName()),
                        "invoiceDate",   String.valueOf(parsed.getInvoiceDate()),
                        "gstNumber",     String.valueOf(parsed.getGstNumber()),
                        "subtotal",      String.valueOf(parsed.getSubtotal()),
                        "taxAmount",     String.valueOf(parsed.getTaxAmount()),
                        "totalAmount",   String.valueOf(parsed.getTotalAmount())
                )
        ));
    }
}
