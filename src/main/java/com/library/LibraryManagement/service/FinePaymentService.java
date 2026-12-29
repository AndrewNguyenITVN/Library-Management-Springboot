package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.FinePaymentDTO;
import com.library.LibraryManagement.entity.FinePayment;
import java.util.List;

public interface FinePaymentService {
    List<FinePaymentDTO> getAllPayments();
    FinePaymentDTO getPaymentById(Integer id);
    List<FinePaymentDTO> getPaymentsByBorrowingId(Integer borrowingId);
    List<FinePaymentDTO> getPaymentsByStatus(FinePayment.PaymentStatus status);
    void createPayment(FinePaymentDTO paymentDTO);
    void updatePayment(Integer id, FinePaymentDTO paymentDTO);
    void updatePaymentStatus(Integer id, FinePayment.PaymentStatus status);
    void deletePayment(Integer id);
}
