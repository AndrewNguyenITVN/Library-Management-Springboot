package com.library.LibraryManagement.service.impl;

import com.library.LibraryManagement.dto.FinePaymentDTO;
import com.library.LibraryManagement.entity.Borrowing;
import com.library.LibraryManagement.entity.FinePayment;
import com.library.LibraryManagement.entity.FinePayment.PaymentStatus;
import com.library.LibraryManagement.exception.BusinessException;
import com.library.LibraryManagement.mapper.FinePaymentMapper;
import com.library.LibraryManagement.repository.BorrowingRepository;
import com.library.LibraryManagement.repository.FinePaymentRepository;
import com.library.LibraryManagement.service.FinePaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Every change locks the borrowing first, then recalculates its finePaid flag from the COMPLETED payments.
 * READ_COMMITTED makes the queries after the lock see payments committed while waiting for it.
 */
@Service
public class FinePaymentServiceImpl implements FinePaymentService {
    @Autowired
    private FinePaymentRepository finePaymentRepository;

    @Autowired
    private BorrowingRepository borrowingRepository;

    @Autowired
    private FinePaymentMapper finePaymentMapper;

    @Override
    public Page<FinePaymentDTO> getAllPayments(Pageable pageable) {
        return finePaymentRepository.findAll(pageable).map(finePaymentMapper::toDTO);
    }

    @Override
    public FinePaymentDTO getPaymentById(Integer id) {
        Optional<FinePayment> payment = finePaymentRepository.findById(id);
        return payment.map(finePaymentMapper::toDTO).orElse(null);
    }

    @Override
    public List<FinePaymentDTO> getPaymentsByBorrowingId(Integer borrowingId) {
        List<FinePayment> payments = finePaymentRepository.findByBorrowingId(borrowingId);
        return convertToDTOList(payments);
    }

    @Override
    public Page<FinePaymentDTO> getPaymentsByStatus(PaymentStatus status, Pageable pageable) {
        return finePaymentRepository.findByStatus(status, pageable).map(finePaymentMapper::toDTO);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void createPayment(FinePaymentDTO paymentDTO) {
        validate(paymentDTO);
        Borrowing borrowing = lockBorrowing(paymentDTO.getBorrowingId());

        FinePayment payment = new FinePayment();
        payment.setBorrowing(borrowing);
        payment.setAmount(paymentDTO.getAmount());
        payment.setPaymentMethod(paymentDTO.getPaymentMethod());
        payment.setStatus(paymentDTO.getStatus() != null ? paymentDTO.getStatus() : PaymentStatus.PENDING);
        payment.setNotes(paymentDTO.getNotes());
        payment.setPaymentDate(LocalDateTime.now());

        if (isCompleted(payment)) {
            requireUnpaid(borrowing);
        }
        finePaymentRepository.save(payment);
        if (isCompleted(payment)) {
            requireNotOverpaid(borrowing);
            refreshFinePaid(borrowing);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updatePayment(Integer id, FinePaymentDTO paymentDTO) {
        validate(paymentDTO);
        Integer currentId = findBorrowingId(id);
        Integer targetId = paymentDTO.getBorrowingId();
        // Lock in id order, so two updates moving payments in opposite directions cannot deadlock
        lockBorrowing(Math.min(currentId, targetId));
        lockBorrowing(Math.max(currentId, targetId));
        FinePayment payment = findPayment(id);
        Borrowing current = payment.getBorrowing();
        Borrowing target = lockBorrowing(targetId);

        boolean wasCompleted = isCompleted(payment);
        boolean moved = !currentId.equals(targetId);

        payment.setBorrowing(target);
        payment.setAmount(paymentDTO.getAmount());
        payment.setPaymentMethod(paymentDTO.getPaymentMethod());
        if (paymentDTO.getStatus() != null) {
            payment.setStatus(paymentDTO.getStatus());
        }
        payment.setNotes(paymentDTO.getNotes());

        if (isCompleted(payment)) {
            if (!wasCompleted || moved) {
                requireUnpaid(target);
            }
            requireNotOverpaid(target);
        }
        if (wasCompleted || isCompleted(payment)) {
            refreshFinePaid(target);
        }
        if (wasCompleted && moved) {
            refreshFinePaid(current);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updatePaymentStatus(Integer id, PaymentStatus status) {
        Borrowing borrowing = lockBorrowing(findBorrowingId(id));
        FinePayment payment = findPayment(id);
        if (payment.getStatus() == status) {
            return;
        }

        boolean wasCompleted = isCompleted(payment);
        payment.setStatus(status);
        if (isCompleted(payment)) {
            requireUnpaid(borrowing);
            requireNotOverpaid(borrowing);
        }
        if (wasCompleted || isCompleted(payment)) {
            refreshFinePaid(borrowing);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deletePayment(Integer id) {
        Borrowing borrowing = lockBorrowing(findBorrowingId(id));
        FinePayment payment = findPayment(id);
        finePaymentRepository.delete(payment);
        if (isCompleted(payment)) {
            refreshFinePaid(borrowing);
        }
    }

    private void validate(FinePaymentDTO paymentDTO) {
        if (paymentDTO.getBorrowingId() == null) {
            throw BusinessException.badRequest("Thiếu mã lượt mượn");
        }
        if (paymentDTO.getAmount() == null || paymentDTO.getAmount().signum() <= 0) {
            throw BusinessException.badRequest("Số tiền thanh toán phải lớn hơn 0");
        }
    }

    private Integer findBorrowingId(Integer paymentId) {
        return finePaymentRepository.findBorrowingIdByPaymentId(paymentId)
                .orElseThrow(() -> paymentNotFound(paymentId));
    }

    private FinePayment findPayment(Integer id) {
        return finePaymentRepository.findById(id).orElseThrow(() -> paymentNotFound(id));
    }

    private BusinessException paymentNotFound(Integer id) {
        return BusinessException.notFound("Không tìm thấy thanh toán với id = " + id);
    }

    private Borrowing lockBorrowing(Integer borrowingId) {
        return borrowingRepository.findByIdForUpdate(borrowingId)
                .orElseThrow(() -> BusinessException.notFound("Mượn trả không tồn tại"));
    }

    private boolean isCompleted(FinePayment payment) {
        return payment.getStatus() == PaymentStatus.COMPLETED;
    }

    private void requireUnpaid(Borrowing borrowing) {
        if (borrowing.getStatus() != 1) {
            throw BusinessException.conflict("Sách chưa được trả nên chưa xác định được tiền phạt");
        }
        if (Boolean.TRUE.equals(borrowing.getFinePaid())) {
            throw BusinessException.conflict("Tiền phạt đã được thanh toán");
        }
    }

    private void requireNotOverpaid(Borrowing borrowing) {
        if (completedAmount(borrowing).compareTo(borrowing.getTotalFine()) > 0) {
            throw BusinessException.conflict("Tổng thanh toán vượt quá tiền phạt "
                    + borrowing.getTotalFine().toPlainString());
        }
    }

    private void refreshFinePaid(Borrowing borrowing) {
        borrowing.setFinePaid(borrowing.getStatus() == 1
                && completedAmount(borrowing).compareTo(borrowing.getTotalFine()) >= 0);
    }

    private BigDecimal completedAmount(Borrowing borrowing) {
        return finePaymentRepository.sumAmount(borrowing.getId(), PaymentStatus.COMPLETED);
    }

    private List<FinePaymentDTO> convertToDTOList(List<FinePayment> payments) {
        return payments.stream()
                .map(finePaymentMapper::toDTO)
                .collect(Collectors.toList());
    }
}
