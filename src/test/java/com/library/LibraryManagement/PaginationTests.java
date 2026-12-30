package com.library.LibraryManagement;

import com.fasterxml.jackson.databind.JsonNode;
import com.library.LibraryManagement.entity.*;
import com.library.LibraryManagement.entity.FinePayment.PaymentStatus;
import com.library.LibraryManagement.repository.*;
import com.library.LibraryManagement.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaginationTests {

    private static final String ADMIN = "page-admin";
    private static final int COUNT = 25;

    @Autowired TestRestTemplate http;
    @Autowired JwtUtils jwtUtils;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired BookRepository bookRepository;
    @Autowired ReaderRepository readerRepository;
    @Autowired BorrowingRepository borrowingRepository;
    @Autowired FinePaymentRepository finePaymentRepository;

    /** Creates 25 rows of each kind once, all owned by the first reader. */
    @BeforeEach
    void seed() {
        if (userRepository.findByusername(ADMIN) == null) {
            User user = new User();
            user.setUsername(ADMIN);
            user.setPassword("unused");
            user.setRole(User.Role.admin);
            userRepository.save(user);
        }
        if (readerRepository.existsByIdentityCard("PAGE1")) {
            return;
        }
        Category category = new Category();
        category.setNameCate("Paging");
        categoryRepository.save(category);
        for (int i = 1; i <= COUNT; i++) {
            Reader reader = new Reader();
            reader.setNameReader("Paging reader " + i);
            reader.setIdentityCard("PAGE" + i);
            reader.setPhone("PAGE" + i);
            readerRepository.save(reader);
            Book book = new Book();
            book.setBookSeri("PAGE" + i);
            book.setNameBook("Paging book " + i);
            book.setCategoryId(category);
            book.setStockQuantity(1);
            bookRepository.save(book);
            Borrowing borrowing = new Borrowing();
            borrowing.setIdentityCard("PAGE1");
            borrowing.setBookSeri("PAGE" + i);
            borrowing.setBookId(book);
            borrowing.setBorrowedAt(new Date(86_400_000L));
            borrowing.setDueDate(new Date(86_400_000L * 2));
            borrowingRepository.save(borrowing);
            FinePayment payment = new FinePayment();
            payment.setBorrowing(borrowing);
            payment.setAmount(BigDecimal.ONE);
            payment.setStatus(PaymentStatus.FAILED);
            finePaymentRepository.save(payment);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/books/search?bookName=paging", "/api/readers/search?nameReader=paging",
            "/api/borrowings/search-by-reader?identityCard=PAGE1", "/api/fine-payments/status/FAILED"})
    void filteredListsArePaged(String url) {
        String next = url.contains("?") ? "&" : "?";
        JsonNode first = get(url);
        assertThat(first.get("data")).hasSize(20);
        assertThat(first.get("pagination").toString())
                .isEqualTo("{\"page\":0,\"size\":20,\"totalElements\":25,\"totalPages\":2}");
        assertThat(get(url + next + "page=1").get("data")).hasSize(5);

        JsonNode beyond = get(url + next + "page=9");
        assertThat(beyond.get("data")).isEmpty();
        assertThat(beyond.get("pagination").get("totalElements").asInt()).isEqualTo(COUNT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/books", "/api/readers", "/api/borrowings", "/api/borrowings/overdue", "/api/fine-payments"})
    void pagesCoverEveryRowOnceInIdOrder(String url) {
        long total = get(url).get("pagination").get("totalElements").asLong();
        List<Integer> ids = new ArrayList<>();
        for (int page = 0; page * 7L < total; page++) {
            get(url + "?size=7&page=" + page).get("data").forEach(item -> ids.add(item.get("id").asInt()));
        }
        assertThat(total).isGreaterThanOrEqualTo(COUNT);
        assertThat(ids).hasSize((int) total).doesNotHaveDuplicates().isSorted();
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101"})
    void outOfRangeValuesAreRejected(String query) {
        ResponseEntity<JsonNode> response = exchange("/api/books?" + query);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("success").asBoolean()).isFalse();
    }

    @Test
    void unpagedResponsesHaveNoPaginationField() {
        assertThat(get("/api/categories").has("pagination")).isFalse();
    }

    private JsonNode get(String url) {
        ResponseEntity<JsonNode> response = exchange(url);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        return response.getBody();
    }

    private ResponseEntity<JsonNode> exchange(String url) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtUtils.generateAccessToken(ADMIN, "admin"));
        return http.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
    }
}
