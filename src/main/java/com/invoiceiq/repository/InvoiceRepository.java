package com.invoiceiq.repository;

import com.invoiceiq.entity.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Page<Invoice> findByUserId(Long userId, Pageable pageable);

    List<Invoice> findByUserId(Long userId);

    Optional<Invoice> findByInvoiceNumberAndUserId(String invoiceNumber, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndIsDuplicate(Long userId, Boolean isDuplicate);

    long countByUserIdAndStatus(Long userId, String status);

    @Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i WHERE i.user.id = :userId")
    BigDecimal sumTotalAmountByUserId(@Param("userId") Long userId);

    @Query("SELECT i FROM Invoice i WHERE i.user.id = :userId AND " +
           "(:invoiceNumber IS NULL OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :invoiceNumber, '%'))) AND " +
           "(:vendor IS NULL OR LOWER(i.vendorName) LIKE LOWER(CONCAT('%', :vendor, '%'))) AND " +
           "(:category IS NULL OR i.category = :category) AND " +
           "(:fromDate IS NULL OR i.invoiceDate >= :fromDate) AND " +
           "(:toDate IS NULL OR i.invoiceDate <= :toDate)")
    Page<Invoice> search(@Param("userId") Long userId,
                         @Param("invoiceNumber") String invoiceNumber,
                         @Param("vendor") String vendor,
                         @Param("category") String category,
                         @Param("fromDate") LocalDate fromDate,
                         @Param("toDate") LocalDate toDate,
                         Pageable pageable);

    @Query("SELECT i.category, SUM(i.totalAmount) FROM Invoice i WHERE i.user.id = :userId GROUP BY i.category")
    List<Object[]> categoryBreakdown(@Param("userId") Long userId);

    @Query("SELECT FUNCTION('DATE_FORMAT', i.invoiceDate, '%Y-%m'), SUM(i.totalAmount) " +
           "FROM Invoice i WHERE i.user.id = :userId GROUP BY FUNCTION('DATE_FORMAT', i.invoiceDate, '%Y-%m') ORDER BY 1")
    List<Object[]> monthlyExpenses(@Param("userId") Long userId);

    List<Invoice> findByUserIdOrderByUploadedAtDesc(Long userId);
}
