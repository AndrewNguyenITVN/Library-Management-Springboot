package com.library.LibraryManagement.controller;

import com.library.LibraryManagement.dto.BookDTO;
import com.library.LibraryManagement.exception.InvalidFileException;
import com.library.LibraryManagement.payload.ResponseData;
import com.library.LibraryManagement.service.BookService;
import com.library.LibraryManagement.service.FileService;
import com.library.LibraryManagement.utils.PageRequests;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@CrossOrigin
@RequestMapping("/api/books")
@Validated
public class BookController {
    @Autowired
    FileService fileService;

    @Autowired
    BookService bookService;

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping
    public ResponseEntity<?> showListOfBooks(@RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                             @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách sách thành công");
        responseData.setPage(bookService.getAllBook(PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<?> addBooks(@RequestParam MultipartFile file,
                                    @Valid @ModelAttribute BookDTO bookDTO) {
        ResponseData responseData = new ResponseData();
        boolean isSuccess = bookService.addBook(file, bookDTO.getBookSeri(), bookDTO.getNameBook(), 
                bookDTO.getCategoryId(), bookDTO.getStockQuantity(),
                bookDTO.getAuthor(), bookDTO.getPublisher(), bookDTO.getPublishYear(), 
                bookDTO.getIsbn(), bookDTO.getDescription(), bookDTO.getLanguage(), 
                bookDTO.getEdition(), bookDTO.getPageCount(), bookDTO.getPrice());
        responseData.setData(isSuccess);
        responseData.setSuccess(isSuccess);
        return new ResponseEntity<>(responseData, isSuccess ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBookFromList(@PathVariable int id) {
        ResponseData responseData = new ResponseData();
        boolean isSuccess = bookService.delBook(id);
        responseData.setSuccess(isSuccess);
        responseData.setData(isSuccess);
        return new ResponseEntity<>(responseData, isSuccess ? HttpStatus.OK : HttpStatus.NOT_FOUND);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateBook(@PathVariable int id,
                                      @RequestParam("file") MultipartFile file,
                                      @Valid @ModelAttribute BookDTO bookDTO) {
        boolean isSuccess = bookService.editBook(id, file, bookDTO.getBookSeri(), bookDTO.getNameBook(), 
                bookDTO.getStockQuantity(), bookDTO.getCategoryId(),
                bookDTO.getAuthor(), bookDTO.getPublisher(), bookDTO.getPublishYear(), 
                bookDTO.getIsbn(), bookDTO.getDescription(), bookDTO.getLanguage(), 
                bookDTO.getEdition(), bookDTO.getPageCount(), bookDTO.getPrice());
        
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(isSuccess);
        responseData.setData(isSuccess);
        return new ResponseEntity<>(responseData, isSuccess ? HttpStatus.OK : HttpStatus.NOT_FOUND);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/search")
    public ResponseEntity<?> searchBooks(@RequestParam String bookName,
                                         @RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                         @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setPage(bookService.searchBook(bookName, PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/search-by-seri")
    public ResponseEntity<?> searchBookByBookSeri(@RequestParam String bookSeri) {
        ResponseData responseData = new ResponseData();
        try {
            BookDTO result = bookService.searchBookByBookSeri(bookSeri);
            responseData.setData(result);
            responseData.setSuccess(true);
        } catch (Exception e) {
            responseData.setSuccess(false);
        }
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<?> handleInvalidFile(InvalidFileException e) {
        ResponseData responseData = new ResponseData();
        responseData.setStatus(HttpStatus.BAD_REQUEST.value());
        responseData.setSuccess(false);
        responseData.setDesc(e.getMessage());
        return new ResponseEntity<>(responseData, HttpStatus.BAD_REQUEST);
    }
}
