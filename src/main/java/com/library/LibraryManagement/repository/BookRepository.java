package com.library.LibraryManagement.repository;

import com.library.LibraryManagement.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Integer> {
    Page<Book> findByNameBookContainingIgnoreCase(String bookName, Pageable pageable);
    Book findByBookSeri(String bookSeri);
    boolean existsByIsbn(String isbn);
    boolean existsByBookSeriAndIdNot(String bookSeri, int id);
    boolean existsByIsbnAndIdNot(String isbn, int id);
    boolean existsByBookSeri(String bookSeri);

    /** Takes one copy in a single statement, so concurrent requests cannot lend the same copy. Returns 0 if none is left. */
    @Modifying
    @Query("update book b set b.stockQuantity = b.stockQuantity - 1 where b.id = :id and b.stockQuantity > 0")
    int takeOneFromStock(@Param("id") int id);

    @Modifying
    @Query("update book b set b.stockQuantity = b.stockQuantity + 1 where b.id = :id")
    void putOneBackInStock(@Param("id") int id);
}
