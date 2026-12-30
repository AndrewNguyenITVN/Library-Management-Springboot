package com.library.LibraryManagement.service.impl;

import com.library.LibraryManagement.dto.BookDTO;
import com.library.LibraryManagement.entity.Book;
import com.library.LibraryManagement.entity.Category;
import com.library.LibraryManagement.exception.BusinessException;
import com.library.LibraryManagement.mapper.BookMapper;
import com.library.LibraryManagement.repository.BookRepository;
import com.library.LibraryManagement.repository.BorrowingRepository;
import com.library.LibraryManagement.repository.CategoryRepository;
import com.library.LibraryManagement.service.BookService;
import com.library.LibraryManagement.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookServiceImpl implements BookService {
    @Autowired
    BookRepository bookRepository;

    @Autowired
    CategoryRepository categoryRepository;

    @Autowired
    BorrowingRepository borrowingRepository;

    @Autowired
    FileService fileService;

    @Autowired
    BookMapper bookMapper;

    @Override
    public List<BookDTO> getAllBook() {
        List<Book> bookList = bookRepository.findAll();
        List<BookDTO> bookDTOList = new ArrayList<>();
        for (Book book : bookList) {
            bookDTOList.add(bookMapper.toDTO(book));
        }
        return bookDTOList;
    }

    @Override
    public void addBook(MultipartFile file, String bookSeri, String nameBook, int categoryId, int stockQuantity,
                        String author, String publisher, Integer publishYear, String isbn, String description,
                        String language, String edition, Integer pageCount, BigDecimal price) {
        String normalizedIsbn = blankToNull(isbn);
        if (bookRepository.existsByBookSeri(bookSeri)) {
            throw BusinessException.conflict("Mã sách đã tồn tại");
        }
        if (normalizedIsbn != null && bookRepository.existsByIsbn(normalizedIsbn)) {
            throw BusinessException.conflict("ISBN đã tồn tại");
        }
        Category category = findCategory(categoryId);

        // Store the file last, so a rejected request leaves no unused image behind
        Book book = new Book();
        book.setImageUrl(fileService.saveFile(file));
        book.setBookSeri(bookSeri);
        book.setNameBook(nameBook);
        book.setStockQuantity(stockQuantity);
        book.setAuthor(author);
        book.setPublisher(publisher);
        book.setPublishYear(publishYear);
        book.setIsbn(normalizedIsbn);
        book.setDescription(description);
        book.setLanguage(language);
        book.setEdition(edition);
        book.setPageCount(pageCount);
        book.setPrice(price);
        book.setRating(BigDecimal.ZERO);
        book.setTotalRatings(0);
        book.setCategoryId(category);
        bookRepository.save(book);
    }

    @Override
    public void editBook(int id, MultipartFile file, String bookSeri, String nameBook, int stockQuantity,
                         int categoryId, String author, String publisher, Integer publishYear, String isbn,
                         String description, String language, String edition, Integer pageCount, BigDecimal price) {
        Book book = bookRepository.findById(id).orElseThrow(() -> bookNotFound(id));
        String normalizedIsbn = blankToNull(isbn);
        if (bookRepository.existsByBookSeriAndIdNot(bookSeri, id)) {
            throw BusinessException.conflict("Mã sách đã tồn tại");
        }
        if (normalizedIsbn != null && bookRepository.existsByIsbnAndIdNot(normalizedIsbn, id)) {
            throw BusinessException.conflict("ISBN đã tồn tại");
        }
        Category category = findCategory(categoryId);

        if (file != null && !file.isEmpty()) {
            book.setImageUrl(fileService.saveFile(file));
        }
        book.setNameBook(nameBook);
        book.setStockQuantity(stockQuantity);
        book.setBookSeri(bookSeri);
        book.setAuthor(author);
        book.setPublisher(publisher);
        book.setPublishYear(publishYear);
        book.setIsbn(normalizedIsbn);
        book.setDescription(description);
        book.setLanguage(language);
        book.setEdition(edition);
        book.setPageCount(pageCount);
        // Clients that do not send a price yet must not erase the stored one
        if (price != null) {
            book.setPrice(price);
        }
        book.setCategoryId(category);
        bookRepository.save(book);
    }

    @Override
    public void delBook(int id) {
        if (!bookRepository.existsById(id)) {
            throw bookNotFound(id);
        }
        if (borrowingRepository.existsByBook(id)) {
            throw BusinessException.conflict("Không thể xóa sách đã có lượt mượn");
        }
        bookRepository.deleteById(id);
    }

    private Category findCategory(int categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy danh mục với id = " + categoryId));
    }

    private BusinessException bookNotFound(int id) {
        return BusinessException.notFound("Không tìm thấy sách với id = " + id);
    }

    /** ISBN is optional but unique, so forms that send it empty must not collide with each other. */
    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    @Override
    public List<BookDTO> searchBook(String bookName) {
        List<Book> bookList = bookRepository.findByNameBookContainingIgnoreCase(bookName);
        List<BookDTO> bookDTOList = new ArrayList<>();

        for (Book book : bookList) {
            bookDTOList.add(bookMapper.toDTO(book));
        }
        return bookDTOList;
    }

    @Override
    public BookDTO searchBookByBookSeri(String bookSeri) {
        Book book = bookRepository.findByBookSeri(bookSeri);
        return bookMapper.toDTO(book);
    }
}
