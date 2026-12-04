package com.invoiceiq.util;

import com.invoiceiq.dto.InvoiceDTO;
import com.invoiceiq.dto.InvoiceItemDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.*;

/**
 * Parses raw OCR text into structured InvoiceDTO fields.
 * Uses multiple fallback patterns per field to handle messy OCR output.
 */
@Component
public class InvoiceParser {

    private static final Logger log = LoggerFactory.getLogger(InvoiceParser.class);

    // ── Date formatters ──────────────────────────────────────────────────────
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd MMM yyyy"),
            DateTimeFormatter.ofPattern("d MMM yyyy"),
            DateTimeFormatter.ofPattern("dd MMMM yyyy"),
            DateTimeFormatter.ofPattern("MMMM dd, yyyy"),
            DateTimeFormatter.ofPattern("MMM dd, yyyy"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy")
    );

    // ── Invoice Number patterns ──────────────────────────────────────────────
    private static final List<String> INV_NO_PATTERNS = List.of(
            "(?i)invoice\\s*(?:no|number|#|num)\\.?\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9\\-/_.]{2,20})",
            "(?i)inv\\s*(?:no|#|num)\\.?\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9\\-/_.]{2,20})",
            "(?i)bill\\s*(?:no|number|#)\\.?\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9\\-/_.]{2,20})",
            "(?i)(?:no|#)\\.?\\s*[:\\-]?\\s*([A-Z]{2,4}[-/]?\\d{3,10})"
    );

    // ── Vendor / Company Name patterns ───────────────────────────────────────
    private static final List<String> VENDOR_PATTERNS = List.of(
            "(?i)(?:sold\\s*by|vendor|supplier|from|billed\\s*by)\\s*[:\\-]?\\s*([A-Za-z][A-Za-z0-9 &.,()\\-]{2,50})",
            "(?i)(?:company|firm|business)\\s*(?:name)?\\s*[:\\-]?\\s*([A-Za-z][A-Za-z0-9 &.,()\\-]{2,50})",
            "(?i)^([A-Z][A-Za-z0-9 &.,]{3,40})(?:\\s*\\n|\\s*pvt|\\s*ltd|\\s*llp|\\s*inc)",
            "(?im)^([A-Z][A-Z0-9 &.,]{3,40}(?:PVT\\.?\\s*LTD|LTD|LLC|INC|CORP|ENTERPRISES|SOLUTIONS|SERVICES|TECHNOLOGIES))"
    );

    // ── Date patterns ────────────────────────────────────────────────────────
    private static final List<String> DATE_PATTERNS = List.of(
            "(?i)invoice\\s*date\\s*[:\\-]?\\s*(\\d{1,2}[/\\-.\\s]\\d{1,2}[/\\-.\\s]\\d{2,4})",
            "(?i)(?:date\\s*of\\s*issue|issue\\s*date|bill\\s*date|date)\\s*[:\\-]?\\s*(\\d{1,2}[/\\-.\\s]\\d{1,2}[/\\-.\\s]\\d{2,4})",
            "(?i)(?:date)\\s*[:\\-]?\\s*(\\d{1,2}\\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+\\d{2,4})",
            "(?i)(\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{4})",
            "(?i)(\\d{4}[/\\-.]\\d{2}[/\\-.]\\d{2})"
    );

    // ── GST Number patterns ──────────────────────────────────────────────────
    private static final List<String> GST_PATTERNS = List.of(
            "(?i)(?:gstin|gst\\s*(?:no|number|in|identification))\\s*[:\\-]?\\s*([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})",
            "(?i)(?:gstin|gst)\\s*[:\\-#]?\\s*([0-9A-Z]{15})",
            "([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z])"
    );

    // ── Total Amount patterns ────────────────────────────────────────────────
    private static final List<String> TOTAL_PATTERNS = List.of(
            "(?i)(?:grand\\s*total|total\\s*amount\\s*(?:due|payable)?|amount\\s*(?:due|payable)|net\\s*payable)\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})",
            "(?i)total\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})(?!\\s*(?:tax|gst|cgst|sgst|igst))",
            "(?i)[₹$]\\s*([\\d,]+\\.\\d{2})\\s*$",
            "(?im)^\\s*total\\s+([\\d,]+\\.?\\d{0,2})\\s*$"
    );

    // ── Tax Amount patterns ──────────────────────────────────────────────────
    private static final List<String> TAX_PATTERNS = List.of(
            "(?i)(?:total\\s*)?(?:cgst\\s*\\+\\s*sgst|igst|total\\s*tax|tax\\s*amount)\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})",
            "(?i)(?:cgst|sgst|igst|vat|tax)\\s*(?:\\(?\\d+%?\\)?)\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})",
            "(?i)tax\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})"
    );

    // ── Subtotal patterns ────────────────────────────────────────────────────
    private static final List<String> SUBTOTAL_PATTERNS = List.of(
            "(?i)(?:sub\\s*total|subtotal|taxable\\s*(?:value|amount)|net\\s*amount|amount\\s*before\\s*tax)\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})",
            "(?i)(?:basic\\s*amount|base\\s*amount)\\s*[:\\-]?\\s*[₹$Rs.]*\\s*([\\d,]+\\.?\\d{0,2})"
    );

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Extracts all invoice fields from raw OCR text.
     */
    public InvoiceDTO parse(String text) {
        if (text == null || text.isBlank()) return new InvoiceDTO();

        // Normalize: collapse multiple spaces, keep newlines
        String normalized = text.replaceAll("[ \\t]+", " ").trim();
        log.debug("Parsing OCR text ({} chars)", normalized.length());

        InvoiceDTO dto = new InvoiceDTO();
        dto.setInvoiceNumber(firstMatch(normalized, INV_NO_PATTERNS));
        dto.setVendorName(cleanVendor(firstMatch(normalized, VENDOR_PATTERNS)));
        dto.setGstNumber(firstMatch(normalized, GST_PATTERNS));
        dto.setInvoiceDate(parseDate(firstMatch(normalized, DATE_PATTERNS)));
        dto.setTotalAmount(parseBigDecimal(firstMatch(normalized, TOTAL_PATTERNS)));
        dto.setTaxAmount(parseBigDecimal(firstMatch(normalized, TAX_PATTERNS)));
        dto.setSubtotal(parseBigDecimal(firstMatch(normalized, SUBTOTAL_PATTERNS)));
        dto.setItems(parseItems(normalized));

        log.info("Parsed → InvNo={} Vendor={} Date={} GST={} Total={}",
                dto.getInvoiceNumber(), dto.getVendorName(), dto.getInvoiceDate(),
                dto.getGstNumber(), dto.getTotalAmount());
        return dto;
    }

    /** Tries each pattern in order and returns the first match group 1, or null. */
    private String firstMatch(String text, List<String> patterns) {
        for (String regex : patterns) {
            try {
                Matcher m = Pattern.compile(regex, Pattern.MULTILINE).matcher(text);
                if (m.find()) {
                    String val = m.group(1).trim();
                    if (!val.isBlank()) return val;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    /** Normalizes date string separators and tries all formatters. */
    private LocalDate parseDate(String raw) {
        if (raw == null) return null;
        // Normalize separators: replace dots and multiple spaces with /
        String cleaned = raw.trim()
                .replaceAll("\\.", "/")
                .replaceAll("\\s+", " ");
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try { return LocalDate.parse(cleaned, fmt); } catch (DateTimeParseException ignored) {}
        }
        // Try with dash separator
        String dashed = cleaned.replace("/", "-");
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try { return LocalDate.parse(dashed, fmt); } catch (DateTimeParseException ignored) {}
        }
        return null;
    }

    /** Parses a string like "1,23,456.78" into BigDecimal. */
    private BigDecimal parseBigDecimal(String raw) {
        if (raw == null || raw.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(raw.replaceAll("[,\\s]", "").trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /** Trims trailing punctuation/noise from vendor name. */
    private String cleanVendor(String raw) {
        if (raw == null) return null;
        return raw.replaceAll("[,;.]+$", "").trim();
    }

    /**
     * Extracts line items from tabular OCR text.
     * Tries multiple table formats.
     */
    private List<InvoiceItemDTO> parseItems(String text) {
        List<InvoiceItemDTO> items = new ArrayList<>();

        // Pattern: "Item Name   Qty   Rate   Amount"  (4 columns)
        Pattern p4 = Pattern.compile(
                "(?m)^\\s*(.{3,40}?)\\s{2,}(\\d+)\\s{1,}([\\d,]+\\.?\\d*)\\s{1,}([\\d,]+\\.?\\d*)\\s*$");
        Matcher m4 = p4.matcher(text);
        while (m4.find()) {
            String name = m4.group(1).trim();
            // Skip header rows
            if (name.equalsIgnoreCase("description") || name.equalsIgnoreCase("item")
                    || name.equalsIgnoreCase("particulars")) continue;
            InvoiceItemDTO item = new InvoiceItemDTO();
            item.setItemName(name);
            item.setQuantity(parseIntSafe(m4.group(2)));
            item.setPrice(parseBigDecimal(m4.group(3)));
            item.setAmount(parseBigDecimal(m4.group(4)));
            items.add(item);
        }

        // Fallback: "Item Name   Amount" (2 columns) if no 4-col items found
        if (items.isEmpty()) {
            Pattern p2 = Pattern.compile(
                    "(?m)^\\s*(.{3,40}?)\\s{2,}([\\d,]+\\.\\d{2})\\s*$");
            Matcher m2 = p2.matcher(text);
            while (m2.find()) {
                String name = m2.group(1).trim();
                if (name.equalsIgnoreCase("total") || name.equalsIgnoreCase("subtotal")
                        || name.equalsIgnoreCase("tax") || name.length() < 3) continue;
                InvoiceItemDTO item = new InvoiceItemDTO();
                item.setItemName(name);
                item.setQuantity(1);
                item.setPrice(parseBigDecimal(m2.group(2)));
                item.setAmount(parseBigDecimal(m2.group(2)));
                items.add(item);
            }
        }

        return items;
    }

    private int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 1; }
    }
}
