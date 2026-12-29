package com.library.LibraryManagement;

import com.library.LibraryManagement.entity.User;
import com.library.LibraryManagement.repository.UserRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthorizationTests {

    private static final String PASSWORD = "secret123";

    @Autowired
    TestRestTemplate http;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtUtils jwtUtils;

    @BeforeEach
    void seedUsers() {
        userRepository.deleteAll();
        saveUser("admin", User.Role.admin);
        saveUser("staff", User.Role.staff);
    }

    @Test
    void anonymousCannotRegister() {
        assertThat(register(null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(userRepository.findByusername("newuser")).isNull();
    }

    @Test
    void staffCannotRegister() {
        assertThat(register("staff").getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(userRepository.findByusername("newuser")).isNull();
    }

    @Test
    void loginStaysPublic() {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/login",
                Map.of("username", "admin", "password", PASSWORD), null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"role\":\"admin\"");
    }

    @Test
    void adminCanRegister() {
        assertThat(register("admin").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(userRepository.findByusername("newuser")).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/books", "/api/borrowings", "/api/readers", "/api/categories", "/api/fine-payments"})
    void listEndpointsRequireLoginAndAllowBothRoles(String url) {
        assertThat(call(HttpMethod.GET, url, null, "admin").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, url, null, "staff").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, url, null, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void onlyAdminCanCreateCategory() {
        Map<String, String> category = Map.of("nameCate", "Test category");
        assertThat(call(HttpMethod.POST, "/api/categories", category, "staff").getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, "/api/categories", category, "admin").getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void invalidInputReturns400InsteadOf403() {
        assertThat(call(HttpMethod.POST, "/api/auth/login", Map.of("username", "", "password", ""), null)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<String> register(String as) {
        return call(HttpMethod.POST, "/api/auth/register",
                Map.of("username", "newuser", "password", PASSWORD, "email", "new@example.com", "role", "admin"), as);
    }

    private ResponseEntity<String> call(HttpMethod method, String url, Object body, String as) {
        HttpHeaders headers = new HttpHeaders();
        if (as != null) {
            headers.setBearerAuth(jwtUtils.generateAccessToken(as, as));
        }
        return http.exchange(url, method, new HttpEntity<>(body, headers), String.class);
    }

    private void saveUser(String username, User.Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setEmail(username + "@example.com");
        user.setRole(role);
        userRepository.save(user);
    }
}
