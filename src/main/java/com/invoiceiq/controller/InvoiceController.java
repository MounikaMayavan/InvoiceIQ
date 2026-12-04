package com.invoiceiq.controller;

import com.invoiceiq.entity.Invoice;
import com.invoiceiq.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping("/upload")
    @Operation(summary = "Upload and process an invoice file")
    public ResponseEntity<Invoice> upload(@RequestParam("file") MultipartFile file,
                                          @AuthenticationPrincipal UserDetails user) throws IOException {
        return ResponseEntity.ok(invoiceService.uploadAndProcess(file, user.getUsername()));
    }

    @GetMapping
    @Operation(summary = "Get paginated list of my invoices")
    public ResponseEntity<Page<Invoice>> list(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "uploadedAt") String sort) {
        return ResponseEntity.ok(invoiceService.getMyInvoices(user.getUsername(), page, size, sort));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice by ID")
    public ResponseEntity<Invoice> getById(@PathVariable Long id,
                                           @AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(invoiceService.getById(id, user.getUsername()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an invoice")
    public ResponseEntity<Void> delete(@PathVariable Long id,
                                       @AuthenticationPrincipal UserDetails user) {
        invoiceService.delete(id, user.getUsername());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @Operation(summary = "Search invoices with filters")
    public ResponseEntity<Page<Invoice>> search(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(required = false) String invoiceNumber,
            @RequestParam(required = false) String vendor,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(invoiceService.search(
                user.getUsername(), invoiceNumber, vendor, category, from, to, page, size));
    }

    @PatchMapping("/{id}/category")
    @Operation(summary = "Update invoice category")
    public ResponseEntity<Invoice> updateCategory(@PathVariable Long id,
                                                  @RequestParam String category,
                                                  @AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(invoiceService.updateCategory(id, category, user.getUsername()));
    }
}
