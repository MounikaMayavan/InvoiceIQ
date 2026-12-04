package com.invoiceiq.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
@Data
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number")
    private String invoiceNumber;

    @Column(name = "vendor_name")
    private String vendorName;

    @Column(name = "invoice_date")
    private LocalDate invoiceDate;

    @Column(name = "gst_number")
    private String gstNumber;

    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_amount")
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount")
    private BigDecimal totalAmount = BigDecimal.ZERO;

    private String category;

    // PENDING, VERIFIED, DUPLICATE, ANOMALY
    private String status = "PENDING";

    @Column(name = "uploaded_file")
    private String uploadedFile;

    @Column(name = "confidence_score")
    private Double confidenceScore = 0.0;

    @Column(name = "is_duplicate")
    private Boolean isDuplicate = false;

    @Column(name = "missing_fields")
    private String missingFields;

    @Column(name = "anomaly_notes")
    private String anomalyNotes;

    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceItem> items = new ArrayList<>();
}
