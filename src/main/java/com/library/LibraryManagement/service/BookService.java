package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.BookDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

public interface BookService {
    Page<BookDTO> getAllBook(Pageable pageable);
    boolean addBook(MultipartFile file, String bookSeri, String nameBook, int categoryId, int stockQuantity,
                    String author, String publisher, Integer publishYear, String isbn, String description,
                    String language, String edition, Integer pageCount, BigDecimal price);
    boolean delBook(int id);
    boolean editBook(int id, MultipartFile file, String bookSeri, String nameBook, int stockQuantity,
                     int categoryId, String author, String publisher, Integer publishYear, String isbn,
                     String description, String language, String edition, Integer pageCount, BigDecimal price);
    Page<BookDTO> searchBook(String keyword, Pageable pageable);
    BookDTO searchBookByBookSeri(String bookSeri);
}
