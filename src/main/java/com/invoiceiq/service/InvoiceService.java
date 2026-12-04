package com.invoiceiq.service;

import com.invoiceiq.ai.InvoiceAnalyzer;
import com.invoiceiq.dto.*;
import com.invoiceiq.entity.*;
import com.invoiceiq.exception.ResourceNotFoundException;
import com.invoiceiq.repository.*;
import com.invoiceiq.util.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final OcrService ocrService;
    private final InvoiceParser invoiceParser;
    private final InvoiceAnalyzer invoiceAnalyzer;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @jakarta.annotation.PostConstruct
    public void init() throws IOException {
        Files.createDirectories(Paths.get(uploadDir));
    }

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf", "image/png", "image/jpeg", "image/jpg"
    );

    /**
     * Saves the uploaded file, runs OCR, parses fields, detects duplicates,
     * runs AI analysis, and persists the invoice.
     */
    public Invoice uploadAndProcess(MultipartFile file, String userEmail) throws IOException {
        validateFile(file);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Save file to disk
        String filename = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path dest = Paths.get(uploadDir).resolve(filename);
        Files.createDirectories(dest.getParent());
        file.transferTo(dest.toFile());

        // OCR extraction
        String rawText = ocrService.extractText(dest.toFile());

        // Log raw OCR text to a file for debugging
        try {
            Path logFile = Paths.get(uploadDir).resolve("ocr_debug_" + System.currentTimeMillis() + ".txt");
            Files.writeString(logFile, "=== RAW OCR TEXT ===\n" + rawText);
            log.info("OCR debug saved to: {}", logFile);
        } catch (Exception ignored) {}

        // Parse fields from OCR text
        InvoiceDTO parsed = invoiceParser.parse(rawText);

        // Build Invoice entity
        Invoice invoice = new Invoice();
        invoice.setUser(user);
        invoice.setUploadedFile(filename);
        invoice.setInvoiceNumber(parsed.getInvoiceNumber());
        invoice.setVendorName(parsed.getVendorName());
        invoice.setInvoiceDate(parsed.getInvoiceDate());
        invoice.setGstNumber(parsed.getGstNumber());
        invoice.setSubtotal(parsed.getSubtotal());
        invoice.setTaxAmount(parsed.getTaxAmount());
        invoice.setTotalAmount(parsed.getTotalAmount());

        // Duplicate detection by invoice number
        if (parsed.getInvoiceNumber() != null) {
            boolean dup = invoiceRepository.findByInvoiceNumberAndUserId(
                    parsed.getInvoiceNumber(), user.getId()).isPresent();
            invoice.setIsDuplicate(dup);
        }

        // Map parsed items
        if (parsed.getItems() != null) {
            for (InvoiceItemDTO itemDTO : parsed.getItems()) {
                InvoiceItem item = new InvoiceItem();
                item.setInvoice(invoice);
                item.setItemName(itemDTO.getItemName());
                item.setQuantity(itemDTO.getQuantity());
                item.setPrice(itemDTO.getPrice());
                item.setAmount(itemDTO.getAmount());
                invoice.getItems().add(item);
            }
        }

        // AI analysis
        invoiceAnalyzer.analyze(invoice);

        return invoiceRepository.save(invoice);
    }

    /** Returns paginated invoices for the authenticated user. */
    public Page<Invoice> getMyInvoices(String email, int page, int size, String sort) {
        Long userId = getUserId(email);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sort));
        return invoiceRepository.findByUserId(userId, pageable);
    }

    /** Returns a single invoice by ID, verifying ownership. */
    public Invoice getById(Long id, String email) {
        Invoice inv = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
        if (!inv.getUser().getEmail().equals(email)) {
            throw new IllegalArgumentException("Access denied");
        }
        return inv;
    }

    /** Deletes an invoice by ID, verifying ownership. */
    public void delete(Long id, String email) {
        Invoice inv = getById(id, email);
        // Remove file from disk
        try { Files.deleteIfExists(Paths.get(uploadDir).resolve(inv.getUploadedFile())); } catch (IOException ignored) {}
        invoiceRepository.delete(inv);
    }

    /** Searches invoices with optional filters. */
    public Page<Invoice> search(String email, String invoiceNumber, String vendor,
                                String category, LocalDate from, LocalDate to, int page, int size) {
        Long userId = getUserId(email);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadedAt"));
        return invoiceRepository.search(userId, invoiceNumber, vendor, category, from, to, pageable);
    }

    /** Builds dashboard statistics for the authenticated user. */
    public DashboardDTO getDashboard(String email) {
        Long userId = getUserId(email);
        DashboardDTO dto = new DashboardDTO();
        dto.setTotalInvoices(invoiceRepository.countByUserId(userId));
        dto.setTotalAmount(invoiceRepository.sumTotalAmountByUserId(userId));
        dto.setDuplicateCount(invoiceRepository.countByUserIdAndIsDuplicate(userId, true));
        dto.setPendingCount(invoiceRepository.countByUserIdAndStatus(userId, "PENDING"));

        // Monthly expenses map
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();
        invoiceRepository.monthlyExpenses(userId)
                .forEach(row -> monthly.put((String) row[0], (BigDecimal) row[1]));
        dto.setMonthlyExpenses(monthly);

        // Category breakdown map
        Map<String, BigDecimal> categories = new LinkedHashMap<>();
        invoiceRepository.categoryBreakdown(userId)
                .forEach(row -> categories.put(
                        row[0] == null ? "Uncategorized" : (String) row[0],
                        (BigDecimal) row[1]));
        dto.setCategoryBreakdown(categories);

        return dto;
    }

    /** Updates the category of an invoice manually. */
    public Invoice updateCategory(Long id, String category, String email) {
        Invoice inv = getById(id, email);
        inv.setCategory(category);
        return invoiceRepository.save(inv);
    }

    /** Returns all invoices for admin view. */
    public Page<Invoice> getAllInvoices(int page, int size) {
        return invoiceRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadedAt")));
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("File is empty");
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Only PDF, PNG, JPG files are allowed");
        }
    }

    private Long getUserId(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"))
                .getId();
    }
}
