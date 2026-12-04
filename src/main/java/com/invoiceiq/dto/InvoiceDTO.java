package com.invoiceiq.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class InvoiceDTO {
    private Long id;
    private String invoiceNumber;
    private String vendorName;
    private LocalDate invoiceDate;
    private String gstNumber;
    private BigDecimal subtotal;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private String category;
    private String status;
    private String uploadedFile;
    private Double confidenceScore;
    private Boolean isDuplicate;
    private String missingFields;
    private String anomalyNotes;
    private List<InvoiceItemDTO> items;
}
