package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.FinePaymentDTO;
import com.library.LibraryManagement.entity.FinePayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface FinePaymentService {
    Page<FinePaymentDTO> getAllPayments(Pageable pageable);
    FinePaymentDTO getPaymentById(Integer id);
    List<FinePaymentDTO> getPaymentsByBorrowingId(Integer borrowingId);
    Page<FinePaymentDTO> getPaymentsByStatus(FinePayment.PaymentStatus status, Pageable pageable);
    void createPayment(FinePaymentDTO paymentDTO);
    void updatePayment(Integer id, FinePaymentDTO paymentDTO);
    void updatePaymentStatus(Integer id, FinePayment.PaymentStatus status);
    void deletePayment(Integer id);
}
