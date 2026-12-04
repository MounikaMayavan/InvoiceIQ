package com.invoiceiq.controller;

import com.invoiceiq.entity.Invoice;
import com.invoiceiq.entity.User;
import com.invoiceiq.repository.UserRepository;
import com.invoiceiq.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin")
public class AdminController {

    private final InvoiceService invoiceService;
    private final UserRepository userRepository;

    @GetMapping("/invoices")
    @Operation(summary = "Get all invoices (admin)")
    public ResponseEntity<Page<Invoice>> allInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(invoiceService.getAllInvoices(page, size));
    }

    @GetMapping("/users")
    @Operation(summary = "Get all users (admin)")
    public ResponseEntity<List<User>> allUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete a user (admin)")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
