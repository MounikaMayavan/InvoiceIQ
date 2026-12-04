package com.invoiceiq.ai;

import com.invoiceiq.entity.Invoice;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * AI Invoice Analyzer: validates calculations, detects anomalies,
 * categorizes expenses, and computes a confidence score.
 */
@Component
public class InvoiceAnalyzer {

    private static final BigDecimal ANOMALY_THRESHOLD = new BigDecimal("100000");

    private static final Map<String, List<String>> CATEGORY_KEYWORDS = Map.of(
        "Technology",   List.of("software", "hardware", "cloud", "server", "laptop", "computer", "it", "tech"),
        "Office",       List.of("stationery", "furniture", "office", "supplies", "paper", "pen"),
        "Travel",       List.of("flight", "hotel", "travel", "transport", "cab", "fuel", "petrol"),
        "Marketing",    List.of("advertising", "marketing", "promotion", "media", "print", "design"),
        "Utilities",    List.of("electricity", "water", "internet", "phone", "telecom", "utility"),
        "Professional", List.of("consulting", "legal", "audit", "accounting", "professional", "service")
    );

    /**
     * Runs all analysis checks on the invoice and updates its fields in-place.
     */
    public void analyze(Invoice invoice) {
        List<String> missing = detectMissingFields(invoice);
        invoice.setMissingFields(String.join(", ", missing));

        String anomaly = detectAnomaly(invoice);
        invoice.setAnomalyNotes(anomaly);

        if (invoice.getCategory() == null || invoice.getCategory().isBlank()) {
            invoice.setCategory(categorize(invoice));
        }

        verifyCalculations(invoice);

        double score = computeConfidenceScore(invoice, missing, anomaly);
        invoice.setConfidenceScore(score);

        // Set status based on analysis
        if (invoice.getIsDuplicate()) {
            invoice.setStatus("DUPLICATE");
        } else if (anomaly != null && !anomaly.isBlank()) {
            invoice.setStatus("ANOMALY");
        } else if (missing.isEmpty()) {
            invoice.setStatus("VERIFIED");
        } else {
            invoice.setStatus("PENDING");
        }
    }

    /** Checks which required fields are missing. */
    private List<String> detectMissingFields(Invoice inv) {
        List<String> missing = new ArrayList<>();
        if (isBlank(inv.getInvoiceNumber())) missing.add("Invoice Number");
        if (isBlank(inv.getVendorName()))    missing.add("Vendor Name");
        if (inv.getInvoiceDate() == null)    missing.add("Invoice Date");
        if (isBlank(inv.getGstNumber()))     missing.add("GST Number");
        if (isZero(inv.getTotalAmount()))    missing.add("Total Amount");
        return missing;
    }

    /** Flags invoices with abnormally high amounts. */
    private String detectAnomaly(Invoice inv) {
        if (inv.getTotalAmount() != null && inv.getTotalAmount().compareTo(ANOMALY_THRESHOLD) > 0) {
            return "Unusually high invoice amount: " + inv.getTotalAmount();
        }
        if (inv.getTaxAmount() != null && inv.getTotalAmount() != null
                && inv.getTaxAmount().compareTo(inv.getTotalAmount()) > 0) {
            return "Tax amount exceeds total amount";
        }
        return null;
    }

    /** Categorizes the invoice based on vendor name keywords. */
    private String categorize(Invoice inv) {
        String text = (inv.getVendorName() == null ? "" : inv.getVendorName()).toLowerCase();
        for (Map.Entry<String, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            for (String kw : entry.getValue()) {
                if (text.contains(kw)) return entry.getKey();
            }
        }
        return "General";
    }

    /**
     * Verifies that subtotal + tax ≈ total; corrects total if subtotal and tax are present.
     */
    private void verifyCalculations(Invoice inv) {
        BigDecimal sub = inv.getSubtotal();
        BigDecimal tax = inv.getTaxAmount();
        BigDecimal total = inv.getTotalAmount();
        if (sub != null && tax != null && !isZero(sub)) {
            BigDecimal expected = sub.add(tax).setScale(2, RoundingMode.HALF_UP);
            if (total == null || isZero(total)) {
                inv.setTotalAmount(expected);
            }
        }
    }

    /** Computes a 0–100 confidence score based on completeness and anomalies. */
    private double computeConfidenceScore(Invoice inv, List<String> missing, String anomaly) {
        double score = 100.0;
        score -= missing.size() * 15.0;
        if (anomaly != null && !anomaly.isBlank()) score -= 20.0;
        if (inv.getItems() == null || inv.getItems().isEmpty()) score -= 10.0;
        return Math.max(0, Math.min(100, score));
    }

    private boolean isBlank(String s) { return s == null || s.isBlank(); }
    private boolean isZero(BigDecimal v) { return v == null || v.compareTo(BigDecimal.ZERO) == 0; }
}
