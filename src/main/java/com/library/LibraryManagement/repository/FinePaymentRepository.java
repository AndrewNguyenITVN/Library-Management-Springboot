package com.library.LibraryManagement.repository;

import com.library.LibraryManagement.entity.FinePayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinePaymentRepository extends JpaRepository<FinePayment, Integer> {
    List<FinePayment> findByBorrowingId(Integer borrowingId);
    Page<FinePayment> findByStatus(FinePayment.PaymentStatus status, Pageable pageable);

    @Query("select p.borrowing.id from FinePayment p where p.id = :id")
    Optional<Integer> findBorrowingIdByPaymentId(@Param("id") Integer id);

    @Query("select coalesce(sum(p.amount), 0) from FinePayment p where p.borrowing.id = :borrowingId and p.status = :status")
    BigDecimal sumAmount(@Param("borrowingId") Integer borrowingId, @Param("status") FinePayment.PaymentStatus status);
}