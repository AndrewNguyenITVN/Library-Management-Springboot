package com.library.LibraryManagement;

import com.fasterxml.jackson.databind.JsonNode;
import com.library.LibraryManagement.entity.Category;
import com.library.LibraryManagement.entity.User;
import com.library.LibraryManagement.repository.CategoryRepository;
import com.library.LibraryManagement.repository.UserRepository;
import com.library.LibraryManagement.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CategoryIdTests {

    private static final String ADMIN = "category-admin";

    @Autowired TestRestTemplate http;
    @Autowired JwtUtils jwtUtils;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;

    @BeforeEach
    void seedAdmin() {
        if (userRepository.findByusername(ADMIN) == null) {
            User user = new User();
            user.setUsername(ADMIN);
            user.setPassword("unused");
            user.setRole(User.Role.admin);
            userRepository.save(user);
        }
    }

    @Test
    void listedIdCanBeUsedToUpdateTheCategory() {
        Category saved = new Category();
        saved.setNameCate("Id test");
        categoryRepository.save(saved);

        int listedId = listedId("Id test");
        assertThat(listedId).isEqualTo(saved.getId());

        assertThat(call(HttpMethod.PUT, "/api/categories/" + listedId, Map.of("nameCate", "Id test renamed"))
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listedId("Id test renamed")).isEqualTo(saved.getId());
    }

    private int listedId(String name) {
        for (JsonNode category : call(HttpMethod.GET, "/api/categories", null).getBody().get("data")) {
            if (name.equals(category.get("nameCate").asText())) {
                return category.get("id").asInt();
            }
        }
        throw new AssertionError("Category not listed: " + name);
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String url, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtUtils.generateAccessToken(ADMIN, "admin"));
        return http.exchange(url, method, new HttpEntity<>(body, headers), JsonNode.class);
    }
}
