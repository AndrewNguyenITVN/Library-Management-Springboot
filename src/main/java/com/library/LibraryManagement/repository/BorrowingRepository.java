package com.library.LibraryManagement.repository;

import com.library.LibraryManagement.entity.Borrowing;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface BorrowingRepository extends JpaRepository<Borrowing, Integer> {
    List<Borrowing> findByIdentityCard(String identityCard);
    Page<Borrowing> findByIdentityCard(String identityCard, Pageable pageable);

    /** Locks the row until the transaction ends, so returns and payments of one borrowing run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from borrowing b where b.id = :id")
    Optional<Borrowing> findByIdForUpdate(@Param("id") int id);
    
    /** Overdue means past due and not returned, whether the status is 0 (borrowed) or 2 (overdue). */
    @Query("select b from borrowing b where b.dueDate < :now and b.status <> 1")
    List<Borrowing> findOverdue(@Param("now") Date now);

    @Query("select b from borrowing b where b.dueDate < :now and b.status <> 1")
    Page<Borrowing> findOverdue(@Param("now") Date now, Pageable pageable);
    
    long countByBorrowedAtBetween(Date startDate, Date endDate);
    List<Borrowing> findByBorrowedAtBetween(Date startDate, Date endDate);

    @Query("select count(b) > 0 from borrowing b where b.bookId.id = :bookId")
    boolean existsByBook(@Param("bookId") int bookId);
}
