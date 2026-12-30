package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.BorrowingDTO;
import com.library.LibraryManagement.entity.Borrowing.DamageStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface BorrowBookService {
    void borrowBook(String identityCard, String bookSeri, String notes);
    void returnBook(int borrowingId, DamageStatus damageStatus, BigDecimal damageFine, String notes);
    Page<BorrowingDTO> getAllBorrowings(Pageable pageable);
    Page<BorrowingDTO> getBorrowingsByIdentityCard(String identityCard, Pageable pageable);
    Page<BorrowingDTO> getOverdueBorrowings(Pageable pageable);
    long countBorrowingsInWeek(int year, int week);
    long countBorrowingsInMonth(int year, int month);
    List<BorrowingDTO> getBorrowingsInWeek(int year, int week);
    List<BorrowingDTO> getBorrowingsInMonth(int year, int month);
    void payFine(int borrowingId, BigDecimal amount, String notes);
}
