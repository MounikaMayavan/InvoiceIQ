package com.invoiceiq.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "invoice_items")
@Data
public class InvoiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(name = "item_name")
    private String itemName;

    private Integer quantity = 1;

    private BigDecimal price = BigDecimal.ZERO;

    private BigDecimal amount = BigDecimal.ZERO;
}
