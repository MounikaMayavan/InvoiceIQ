package com.invoiceiq.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class InvoiceItemDTO {
    private Long id;
    private String itemName;
    private Integer quantity;
    private BigDecimal price;
    private BigDecimal amount;
}
