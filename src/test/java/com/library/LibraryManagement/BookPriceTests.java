package com.library.LibraryManagement;

import com.library.LibraryManagement.entity.Book;
import com.library.LibraryManagement.entity.Category;
import com.library.LibraryManagement.entity.User;
import com.library.LibraryManagement.repository.BookRepository;
import com.library.LibraryManagement.repository.CategoryRepository;
import com.library.LibraryManagement.repository.UserRepository;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BookPriceTests {

    private static final String ADMIN = "price-admin";

    @Autowired TestRestTemplate http;
    @Autowired JwtUtils jwtUtils;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired BookRepository bookRepository;

    String seri;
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
        seri = "P" + UUID.randomUUID().toString().substring(0, 8);
        Category category = new Category();
        category.setNameCate(seri);
        categoryId = categoryRepository.save(category).getId();
    }

    @Test
    void createStoresAndReturnsPrice() {
        assertThat(send(HttpMethod.POST, "/api/books", "75000.50").getStatusCode().value()).isEqualTo(201);
        assertThat(book().getPrice()).isEqualByComparingTo("75000.50");

        String body = http.exchange("/api/books/search-by-seri?bookSeri=" + seri, HttpMethod.GET,
                new HttpEntity<>(auth()), String.class).getBody();
        assertThat(body).contains("\"price\":75000.50");
    }

    @Test
    void updateChangesPriceButKeepsItWhenOmitted() {
        send(HttpMethod.POST, "/api/books", "75000");
        String url = "/api/books/" + book().getId();

        assertThat(send(HttpMethod.PUT, url, "90000").getStatusCode().value()).isEqualTo(200);
        assertThat(book().getPrice()).isEqualByComparingTo("90000");
        assertThat(send(HttpMethod.PUT, url, null).getStatusCode().value()).isEqualTo(200);
        assertThat(book().getPrice()).isEqualByComparingTo("90000");
    }

    @Test
    void negativePriceIsRejected() {
        assertThat(send(HttpMethod.POST, "/api/books", "-1").getStatusCode().value()).isEqualTo(400);
        assertThat(book()).isNull();
    }

    private Book book() {
        return bookRepository.findByBookSeri(seri);
    }

    private HttpHeaders auth() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtUtils.generateAccessToken(ADMIN, "admin"));
        return headers;
    }

    private ResponseEntity<String> send(HttpMethod method, String url, String price) {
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
        if (price != null) {
            form.add("price", price);
        }
        return http.exchange(url, method, new HttpEntity<>(form, auth()), String.class);
    }
}
