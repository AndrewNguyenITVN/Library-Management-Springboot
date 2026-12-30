package com.library.LibraryManagement.controller;

import com.library.LibraryManagement.entity.Book;
import com.library.LibraryManagement.entity.Category;
import com.library.LibraryManagement.exception.GlobalExceptionHandler;
import com.library.LibraryManagement.repository.BookRepository;
import com.library.LibraryManagement.repository.CategoryRepository;
import com.library.LibraryManagement.service.impl.BookServiceImpl;
import com.library.LibraryManagement.service.impl.FileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookControllerUploadTests {

    @TempDir
    Path uploads;

    BookRepository bookRepository = mock(BookRepository.class);
    Book book = new Book();
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        FileServiceImpl fileService = new FileServiceImpl();
        ReflectionTestUtils.setField(fileService, "rootPath", uploads.toString());
        BookServiceImpl bookService = new BookServiceImpl();
        ReflectionTestUtils.setField(bookService, "bookRepository", bookRepository);
        ReflectionTestUtils.setField(bookService, "fileService", fileService);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        when(categoryRepository.findById(1)).thenReturn(Optional.of(new Category()));
        ReflectionTestUtils.setField(bookService, "categoryRepository", categoryRepository);
        BookController controller = new BookController();
        ReflectionTestUtils.setField(controller, "bookService", bookService);
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();

        book.setImageUrl("old.png");
        when(bookRepository.findById(1)).thenReturn(Optional.of(book));
    }

    @Test
    void createWithInvalidFileReturns400() throws Exception {
        send(HttpMethod.POST, "/api/books", "shell.jsp")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.desc").isNotEmpty());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void updateWithInvalidFileReturns400AndKeepsBook() throws Exception {
        send(HttpMethod.PUT, "/api/books/1", "shell.jsp")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
        verify(bookRepository, never()).save(any());
        assertThat(book.getImageUrl()).isEqualTo("old.png");
    }

    @Test
    void updateWithImageStoresGeneratedName() throws Exception {
        send(HttpMethod.PUT, "/api/books/1", "../new.png").andExpect(status().isOk());
        assertThat(book.getImageUrl()).matches("[0-9a-f-]{36}\\.png");
    }

    @Test
    void updateMissingBookStillReturns404() throws Exception {
        send(HttpMethod.PUT, "/api/books/99", "new.png").andExpect(status().isNotFound());
    }

    private ResultActions send(HttpMethod method, String url, String fileName) throws Exception {
        return mvc.perform(multipart(method, url)
                .file(new MockMultipartFile("file", fileName, "image/png", new byte[]{1}))
                .param("bookSeri", "BK1").param("nameBook", "Name").param("author", "Author")
                .param("categoryId", "1").param("stockQuantity", "1"));
    }
}
