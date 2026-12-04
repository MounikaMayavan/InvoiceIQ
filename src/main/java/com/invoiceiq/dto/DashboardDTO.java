package com.invoiceiq.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Map;

@Data
public class DashboardDTO {
    private long totalInvoices;
    private BigDecimal totalAmount;
    private long duplicateCount;
    private long pendingCount;
    private Map<String, BigDecimal> monthlyExpenses;
    private Map<String, BigDecimal> categoryBreakdown;
}
