package com.library.LibraryManagement;

import com.library.LibraryManagement.entity.*;
import com.library.LibraryManagement.entity.FinePayment.PaymentStatus;
import com.library.LibraryManagement.entity.Reader.ReaderStatus;
import com.library.LibraryManagement.repository.*;
import com.library.LibraryManagement.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BorrowingFlowTests {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final String STAFF = "flow-staff";

    @Autowired TestRestTemplate http;
    @Autowired JwtUtils jwtUtils;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired BookRepository bookRepository;
    @Autowired ReaderRepository readerRepository;
    @Autowired BorrowingRepository borrowingRepository;
    @Autowired FinePaymentRepository finePaymentRepository;

    Book book;
    Reader reader;

    @BeforeEach
    void seed() {
        if (userRepository.findByusername(STAFF) == null) {
            User user = new User();
            user.setUsername(STAFF);
            user.setPassword("unused");
            user.setRole(User.Role.admin);
            userRepository.save(user);
        }
        String id = "T" + SEQUENCE.incrementAndGet();
        Category category = new Category();
        category.setNameCate(id);
        categoryRepository.save(category);
        book = new Book();
        book.setBookSeri(id);
        book.setNameBook(id);
        book.setCategoryId(category);
        book.setStockQuantity(5);
        bookRepository.save(book);
        reader = new Reader();
        reader.setNameReader(id);
        reader.setIdentityCard(id);
        reader.setPhone(id);
        readerRepository.save(reader);
    }

    // ---- borrow

    @Test
    void borrowTakesOneCopy() {
        assertThat(borrow().getStatusCode().value()).isEqualTo(201);
        assertThat(stock()).isEqualTo(4);
        assertThat(readerRepository.findById(reader.getId()).orElseThrow().getTotalBorrowed()).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(value = ReaderStatus.class, names = {"SUSPENDED", "BLOCKED"})
    void inactiveReaderCannotBorrow(ReaderStatus status) {
        reader.setStatus(status);
        readerRepository.save(reader);
        assertRejected(borrow(), 409);
        assertThat(stock()).isEqualTo(5);
    }

    @Test
    void cardIsValidThroughItsExpiryDate() {
        setCardExpiry(LocalDate.now().minusDays(1));
        assertRejected(borrow(), 409);
        setCardExpiry(LocalDate.now());
        assertThat(borrow().getStatusCode().value()).isEqualTo(201);
    }

    @Test
    void unknownReaderOrBookIsNotFound() {
        assertRejected(call(HttpMethod.POST, "/api/borrowings", Map.of("identityCard", "none", "bookSeri", book.getBookSeri())), 404);
        assertRejected(call(HttpMethod.POST, "/api/borrowings", Map.of("identityCard", reader.getIdentityCard(), "bookSeri", "none")), 404);
    }

    @Test
    void lastCopyIsLentOnlyOnce() throws Exception {
        book.setStockQuantity(1);
        bookRepository.save(book);
        assertThat(concurrently(this::borrow)).containsExactlyInAnyOrder(201, 409, 409, 409, 409, 409, 409, 409);
        assertThat(stock()).isZero();
        assertThat(borrowingRepository.findByIdentityCard(reader.getIdentityCard())).hasSize(1);
        assertThat(readerRepository.findById(reader.getId()).orElseThrow().getTotalBorrowed()).isEqualTo(1);
    }

    // ---- return

    @Test
    void returnOnTimeOwesNothing() {
        int id = borrowed(0);
        assertThat(giveBack(id, null, null).getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(id).getFinePaid()).isTrue();
        assertThat(stock()).isEqualTo(5);
    }

    @Test
    void lateReturnIsFinedAndCounted() {
        int id = returned(10, null, null);
        assertThat(borrowing(id).getFineAmount()).isEqualByComparingTo("100000");
        assertThat(borrowing(id).getFinePaid()).isFalse();
        assertThat(readerRepository.findById(reader.getId()).orElseThrow().getTotalOverdue()).isEqualTo(1);
    }

    @Test
    void lostBookIsNotRestocked() {
        returned(0, "LOST", "200000");
        assertThat(stock()).isEqualTo(4);
    }

    @Test
    void negativeDamageFineIsRejected() {
        int id = borrowed(0);
        assertRejected(giveBack(id, "MINOR", "-1"), 400);
        assertThat(borrowing(id).getStatus()).isZero();
    }

    @Test
    void bookIsReturnedOnlyOnce() throws Exception {
        int id = borrowed(0);
        assertThat(concurrently(() -> giveBack(id, null, null)))
                .containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409, 409, 409);
        assertThat(stock()).isEqualTo(5);
    }

    // ---- overdue list

    @ParameterizedTest
    @CsvSource({"0, 10, true", "2, 10, true", "0, 0, false", "1, 10, false"})
    void overdueListHasEveryLateUnreturnedBorrowing(int status, int daysLate, boolean listed) {
        Borrowing borrowing = borrowing(borrowed(daysLate));
        borrowing.setStatus(status);
        borrowingRepository.save(borrowing);

        String body = call(HttpMethod.GET, "/api/borrowings/overdue?size=100", null).getBody();
        assertThat(body.contains("\"bookSeri\":\"" + book.getBookSeri() + "\"")).isEqualTo(listed);
    }

    // ---- fines

    @Test
    void fineCannotBePaidBeforeReturn() {
        int id = borrowed(10);
        assertRejected(pay(id, "0"), 409);
        assertRejected(createPayment(id, "1000", PaymentStatus.COMPLETED), 409);
        giveBack(id, null, null);
        assertThat(borrowing(id).getFinePaid()).isFalse();
    }

    @Test
    void payingRequiresOverduePlusDamageAndRecordsPayment() {
        int id = returned(10, "MAJOR", "200000");
        assertRejected(pay(id, "0"), 400);
        assertRejected(pay(id, "100000"), 400);
        assertRejected(pay(id, "300001"), 400);
        assertThat(borrowing(id).getFinePaid()).isFalse();

        assertThat(pay(id, "300000").getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(id).getFinePaid()).isTrue();
        assertThat(finePaymentRepository.findByBorrowingId(id)).singleElement().satisfies(payment -> {
            assertThat(payment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(payment.getAmount()).isEqualByComparingTo("300000");
        });
        assertRejected(pay(id, "300000"), 409);
    }

    @Test
    void fineIsPaidOnlyOnce() throws Exception {
        int id = returned(10, null, null);
        assertThat(concurrently(() -> pay(id, "100000")))
                .containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409, 409, 409);
        assertThat(finePaymentRepository.findByBorrowingId(id)).hasSize(1);
    }

    @Test
    void finePaidFollowsPayments() {
        int id = returned(10, null, null);
        createPayment(id, "40000", PaymentStatus.COMPLETED);
        assertThat(borrowing(id).getFinePaid()).isFalse();
        createPayment(id, "60000", PaymentStatus.PENDING);
        assertThat(borrowing(id).getFinePaid()).isFalse();
        int pending = finePaymentRepository.findByBorrowingId(id).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING).findFirst().orElseThrow().getId();

        assertThat(setStatus(pending, PaymentStatus.COMPLETED).getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(id).getFinePaid()).isTrue();
        setStatus(pending, PaymentStatus.REFUNDED);
        assertThat(borrowing(id).getFinePaid()).isFalse();
        assertThat(pay(id, "60000").getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(id).getFinePaid()).isTrue();

        int completed = finePaymentRepository.findByBorrowingId(id).stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED).findFirst().orElseThrow().getId();
        assertThat(call(HttpMethod.DELETE, "/api/fine-payments/" + completed, null).getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(id).getFinePaid()).isFalse();
    }

    @Test
    void overpaymentIsRolledBack() {
        int id = returned(10, null, null);
        assertRejected(createPayment(id, "100001", PaymentStatus.COMPLETED), 409);
        assertThat(finePaymentRepository.findByBorrowingId(id)).isEmpty();

        createPayment(id, "100000", PaymentStatus.COMPLETED);
        int payment = finePaymentRepository.findByBorrowingId(id).get(0).getId();
        assertRejected(updatePayment(payment, id, "100001"), 409);
        assertThat(finePaymentRepository.findById(payment).orElseThrow().getAmount()).isEqualByComparingTo("100000");
        assertThat(borrowing(id).getFinePaid()).isTrue();
    }

    @Test
    void movingPaymentUpdatesBothBorrowings() {
        int first = returned(10, null, null);
        int second = returned(10, null, null);
        createPayment(first, "100000", PaymentStatus.COMPLETED);
        int payment = finePaymentRepository.findByBorrowingId(first).get(0).getId();

        assertThat(updatePayment(payment, second, "100000").getStatusCode().value()).isEqualTo(200);
        assertThat(borrowing(first).getFinePaid()).isFalse();
        assertThat(borrowing(second).getFinePaid()).isTrue();
    }

    @Test
    void pendingPaymentsCannotBothComplete() throws Exception {
        int id = returned(10, null, null);
        for (int i = 0; i < 8; i++) {
            createPayment(id, "100000", PaymentStatus.PENDING);
        }
        AtomicInteger next = new AtomicInteger();
        List<Integer> ids = finePaymentRepository.findByBorrowingId(id).stream().map(FinePayment::getId).toList();
        assertThat(concurrently(() -> setStatus(ids.get(next.getAndIncrement()), PaymentStatus.COMPLETED)))
                .containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409, 409, 409);
    }

    @Test
    void invalidOrUnknownPaymentIsRejected() {
        int id = returned(10, null, null);
        assertRejected(createPayment(id, "0", null), 400);
        assertRejected(createPayment(-1, "1000", null), 404);
        assertRejected(setStatus(-1, PaymentStatus.COMPLETED), 404);
        assertRejected(call(HttpMethod.DELETE, "/api/fine-payments/-1", null), 404);
    }

    // ---- helpers

    private ResponseEntity<String> borrow() {
        return call(HttpMethod.POST, "/api/borrowings",
                Map.of("identityCard", reader.getIdentityCard(), "bookSeri", book.getBookSeri()));
    }

    /** Borrows the book, then moves the due date so it is the given number of days late. */
    private int borrowed(int daysLate) {
        assertThat(borrow().getStatusCode().value()).isEqualTo(201);
        Borrowing borrowing = borrowingRepository.findByIdentityCard(reader.getIdentityCard()).stream()
                .max(java.util.Comparator.comparingInt(Borrowing::getId)).orElseThrow();
        if (daysLate > 0) {
            borrowing.setDueDate(Date.from(Instant.now().minus(Duration.ofDays(daysLate)).minusSeconds(60)));
            borrowingRepository.save(borrowing);
        }
        return borrowing.getId();
    }

    private int returned(int daysLate, String damageStatus, String damageFine) {
        int id = borrowed(daysLate);
        assertThat(giveBack(id, damageStatus, damageFine).getStatusCode().value()).isEqualTo(200);
        return id;
    }

    private ResponseEntity<String> giveBack(int id, String damageStatus, String damageFine) {
        Map<String, Object> body = new HashMap<>();
        body.put("identityCard", reader.getIdentityCard());
        body.put("bookSeri", book.getBookSeri());
        body.put("damageStatus", damageStatus);
        body.put("damageFine", damageFine);
        return call(HttpMethod.PUT, "/api/borrowings/" + id + "/return", body);
    }

    private ResponseEntity<String> pay(int id, String amount) {
        return call(HttpMethod.POST, "/api/borrowings/" + id + "/fine-payments?amount=" + amount, null);
    }

    private ResponseEntity<String> createPayment(int borrowingId, String amount, PaymentStatus status) {
        Map<String, Object> body = new HashMap<>();
        body.put("borrowingId", borrowingId);
        body.put("amount", new BigDecimal(amount));
        body.put("status", status);
        return call(HttpMethod.POST, "/api/fine-payments", body);
    }

    private ResponseEntity<String> updatePayment(int id, int borrowingId, String amount) {
        return call(HttpMethod.PUT, "/api/fine-payments/" + id, Map.of("borrowingId", borrowingId, "amount", amount));
    }

    private ResponseEntity<String> setStatus(int id, PaymentStatus status) {
        return call(HttpMethod.PATCH, "/api/fine-payments/" + id + "/status?status=" + status, null);
    }

    private ResponseEntity<String> call(HttpMethod method, String url, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtUtils.generateAccessToken(STAFF, "admin"));
        return http.exchange(url, method, new HttpEntity<>(body, headers), String.class);
    }

    private void assertRejected(ResponseEntity<String> response, int status) {
        assertThat(response.getStatusCode().value()).isEqualTo(status);
        assertThat(response.getBody()).contains("\"success\":false");
    }

    private List<Integer> concurrently(Callable<ResponseEntity<String>> request) throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return request.call().getStatusCode().value();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }

    private int stock() {
        return bookRepository.findById(book.getId()).orElseThrow().getStockQuantity();
    }

    private Borrowing borrowing(int id) {
        return borrowingRepository.findById(id).orElseThrow();
    }

    private void setCardExpiry(LocalDate date) {
        reader.setCardExpiryDate(java.sql.Date.valueOf(date));
        readerRepository.save(reader);
    }
}
