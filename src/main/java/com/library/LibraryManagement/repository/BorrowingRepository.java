package com.library.LibraryManagement.repository;

import com.library.LibraryManagement.entity.Borrowing;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface BorrowingRepository extends JpaRepository<Borrowing, Integer> {
    List<Borrowing> findByIdentityCard(String identityCard);

    /** Locks the row until the transaction ends, so returns and payments of one borrowing run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from borrowing b where b.id = :id")
    Optional<Borrowing> findByIdForUpdate(@Param("id") int id);
    
    List<Borrowing> findByDueDateBeforeAndStatus(Date date, Integer status);
    
    long countByBorrowedAtBetween(Date startDate, Date endDate);
    List<Borrowing> findByBorrowedAtBetween(Date startDate, Date endDate);
}
