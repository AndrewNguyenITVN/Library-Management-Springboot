package com.library.LibraryManagement.repository;

import com.library.LibraryManagement.entity.Reader;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReaderRepository extends JpaRepository<Reader, Integer> {
    boolean existsByIdentityCard(String identityCard);
    boolean existsByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhoneAndIdNot(String phone, int id);
    boolean existsByEmailAndIdNot(String email, int id);
    //List<Reader> getAllReaders();
    List<Reader> findByNameReaderContainingIgnoreCase(String nameReader);
    Reader findByIdentityCard(String identityCard);

    @Modifying
    @Query("update reader r set r.totalBorrowed = coalesce(r.totalBorrowed, 0) + 1 where r.id = :id")
    void incrementTotalBorrowed(@Param("id") int id);

    @Modifying
    @Query("update reader r set r.totalOverdue = coalesce(r.totalOverdue, 0) + 1 where r.id = :id")
    void incrementTotalOverdue(@Param("id") int id);

}
