package com.library.LibraryManagement;

import com.library.LibraryManagement.entity.*;
import com.library.LibraryManagement.repository.*;
import com.library.LibraryManagement.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BookReaderErrorTests {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final String ADMIN = "error-admin";

    @Autowired TestRestTemplate http;
    @Autowired JwtUtils jwtUtils;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired BookRepository bookRepository;
    @Autowired ReaderRepository readerRepository;
    @Autowired BorrowingRepository borrowingRepository;

    String id;
    int categoryId;

    @BeforeEach
    void seed() {
        if (userRepository.findByusername(ADMIN) == null) {
            User user = new User();
            user.setUsername(ADMIN);
            user.setPassword("unused");
            user.setRole(User.Role.admin);
            userRepository.save(user);
        }
        id = "E" + SEQUENCE.incrementAndGet();
        Category category = new Category();
        category.setNameCate(id);
        categoryId = categoryRepository.save(category).getId();
    }

    // ---- books

    @Test
    void duplicateSeriOrIsbnIsConflict() {
        assertOk(book(HttpMethod.POST, "", id, id + "-isbn", categoryId), 201);
        assertError(book(HttpMethod.POST, "", id, null, categoryId), 409, "Mã sách đã tồn tại");
        assertError(book(HttpMethod.POST, "", id + "b", id + "-isbn", categoryId), 409, "ISBN đã tồn tại");
    }

    @Test
    void booksWithEmptyIsbnDoNotCollide() {
        assertOk(book(HttpMethod.POST, "", id, "", categoryId), 201);
        assertOk(book(HttpMethod.POST, "", id + "b", "", categoryId), 201);
    }

    @Test
    void unknownCategoryIsNotFound() {
        assertError(book(HttpMethod.POST, "", id, null, 999999), 404, "danh mục");
    }

    @Test
    void updateChecksOtherBooksButNotItself() {
        book(HttpMethod.POST, "", id, id + "-isbn", categoryId);
        book(HttpMethod.POST, "", id + "b", null, categoryId);
        String path = "/" + bookRepository.findByBookSeri(id).getId();

        assertOk(book(HttpMethod.PUT, path, id, id + "-isbn", categoryId), 200);
        assertError(book(HttpMethod.PUT, path, id + "b", null, categoryId), 409, "Mã sách đã tồn tại");
        assertThat(bookRepository.findByBookSeri(id)).isNotNull();
        assertError(book(HttpMethod.PUT, "/999999", id + "c", null, categoryId), 404, "Không tìm thấy sách");
    }

    @Test
    void deleteReportsMissingAndBorrowedBooks() {
        assertError(call(HttpMethod.DELETE, "/api/books/999999", null), 404, "Không tìm thấy sách");

        book(HttpMethod.POST, "", id, null, categoryId);
        reader(HttpMethod.POST, "", id, phone(1), null);
        Book book = bookRepository.findByBookSeri(id);
        Borrowing borrowing = new Borrowing();
        borrowing.setBookId(book);
        borrowing.setBookSeri(id);
        borrowing.setIdentityCard(id);
        borrowing.setBorrowedAt(new Date());
        borrowing.setDueDate(new Date());
        borrowingRepository.save(borrowing);
        assertError(call(HttpMethod.DELETE, "/api/books/" + book.getId(), null), 409, "lượt mượn");

        borrowingRepository.delete(borrowing);
        assertOk(call(HttpMethod.DELETE, "/api/books/" + book.getId(), null), 200);
        assertThat(bookRepository.existsById(book.getId())).isFalse();
    }

    // ---- readers

    @Test
    void duplicateReaderFieldsAreConflicts() {
        assertOk(reader(HttpMethod.POST, "", id, phone(1), id + "@example.com"), 201);
        assertError(reader(HttpMethod.POST, "", id, phone(2), null), 409, "căn cước");
        assertError(reader(HttpMethod.POST, "", id + "b", phone(1), null), 409, "điện thoại");
        assertError(reader(HttpMethod.POST, "", id + "b", phone(2), id + "@example.com"), 409, "Email");
    }

    @Test
    void readersWithEmptyEmailDoNotCollide() {
        assertOk(reader(HttpMethod.POST, "", id, phone(1), ""), 201);
        assertOk(reader(HttpMethod.POST, "", id + "b", phone(2), ""), 201);
    }

    @Test
    void readerDatesAreStored() {
        reader(HttpMethod.POST, "", id, phone(1), null);
        assertThat(readerRepository.findByIdentityCard(id).getDateOfBirth().toString()).startsWith("2000-01-31");
    }

    @Test
    void updateReaderChecksOtherReadersButNotItself() {
        reader(HttpMethod.POST, "", id, phone(1), id + "@example.com");
        reader(HttpMethod.POST, "", id + "b", phone(2), null);
        String path = "/" + readerRepository.findByIdentityCard(id).getId();

        assertOk(reader(HttpMethod.PUT, path, id, phone(1), id + "@example.com"), 200);
        assertError(reader(HttpMethod.PUT, path, id, phone(2), null), 409, "điện thoại");
        assertError(reader(HttpMethod.PUT, "/999999", id, phone(3), null), 404, "Không tìm thấy độc giả");
    }

    // ---- shared handlers

    @Test
    void invalidInputNamesTheField() {
        assertError(reader(HttpMethod.POST, "", id, "123", null), 400, "phone: Phone number must be 10 digits");
    }

    @Test
    void uncheckedDuplicateIsConflictWithoutDatabaseDetails() {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/categories", Map.of("nameCate", id));
        assertError(response, 409, "bị trùng");
        assertThat(response.getBody()).doesNotContainIgnoringCase("constraint");
    }

    // ---- helpers

    private String phone(int n) {
        return String.format("09%06d%02d", SEQUENCE.get(), n);
    }

    private ResponseEntity<String> reader(HttpMethod method, String path, String identityCard, String phone, String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("nameReader", id);
        body.put("identityCard", identityCard);
        body.put("phone", phone);
        body.put("email", email);
        body.put("dateOfBirth", "2000-01-31");
        return call(method, "/api/readers" + path, body);
    }

    private ResponseEntity<String> book(HttpMethod method, String path, String seri, String isbn, int categoryId) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(new byte[]{1}) {
            @Override
            public String getFilename() {
                return "cover.png";
            }
        });
        form.add("bookSeri", seri);
        form.add("nameBook", "Name");
        form.add("author", "Author");
        form.add("categoryId", String.valueOf(categoryId));
        form.add("stockQuantity", "1");
        if (isbn != null) {
            form.add("isbn", isbn);
        }
        return call(method, "/api/books" + path, form);
    }

    private ResponseEntity<String> call(HttpMethod method, String url, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtUtils.generateAccessToken(ADMIN, "admin"));
        return http.exchange(url, method, new HttpEntity<>(body, headers), String.class);
    }

    private void assertOk(ResponseEntity<String> response, int status) {
        assertThat(response.getStatusCode().value()).as(response.getBody()).isEqualTo(status);
        assertThat(response.getBody()).contains("\"success\":true");
    }

    private void assertError(ResponseEntity<String> response, int status, String message) {
        assertThat(response.getStatusCode().value()).as(response.getBody()).isEqualTo(status);
        assertThat(response.getBody()).contains("\"success\":false").contains(message);
    }
}
