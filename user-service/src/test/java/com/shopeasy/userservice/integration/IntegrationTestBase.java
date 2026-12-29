package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;   // Spring Boot 4 location
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.repository.RoleRepository;
import com.shopeasy.userservice.repository.UserRepository;

/**
 * Parent class for every integration test.
 * Starts the WHOLE application (real security, MySQL, Redis, Kafka from Docker)
 * and gives child classes MockMvc plus helpers: unique email/phone, register, login, admin user.
 * Docker (docker compose up -d mysql redis kafka) must be running before these tests run.
 */
@SpringBootTest                 // start the full app, like Run As > Spring Boot App
@AutoConfigureMockMvc           // give us MockMvc to send HTTP requests into it
public abstract class IntegrationTestBase {   // abstract: not a test itself, only extended

    /** One valid password (8+ characters) used by all tests. */
    protected static final String PASSWORD = "Secret@123";

    /** The "curl inside Java": sends requests straight into the running app. */
    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected RoleRepository roleRepository;

    /** A logged-in test user. */
    protected record TestUser(Long id, String email, String accessToken, String refreshToken) { }

    /** A new email every call, e.g. it-3f9a1c2e@test.com, so runs never clash (no 409). */
    protected String uniqueEmail() {
        return "it-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    /** A new valid mobile number every call: 9 + 9 random digits (phone numbers must be unique). */
    protected String uniquePhone() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }

    /** A valid registration body. */
    protected String registerJson(String email, String password) {
        return """
                {"email":"%s","password":"%s","firstName":"Test","lastName":"User",
                 "phone":"%s","acceptedTerms":true}
                """.formatted(email, password, uniquePhone());
    }

    /** Registers a user, fails the test if the answer is not 201, and returns the new user's id. */
    protected Long register(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, password)))
               .andExpect(status().isCreated())
               .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    /** Logs in, checks 200 OK, and returns the whole JSON response. */
    protected String loginJson(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
               .andExpect(status().isOk())
               .andReturn().getResponse().getContentAsString();
    }

    /** Logs in and returns only the access token. */
    protected String loginAndGetToken(String email, String password) throws Exception {
        return JsonPath.read(loginJson(email, password), "$.accessToken");
    }

    /** Registers + logs in a brand-new user. */
    protected TestUser newUser() throws Exception {
        String email = uniqueEmail();
        Long id = register(email, PASSWORD);
        String json = loginJson(email, PASSWORD);
        return new TestUser(id, email, JsonPath.read(json, "$.accessToken"), JsonPath.read(json, "$.refreshToken"));
    }

    /** A brand-new user who also has ROLE_ADMIN (role added in the database, then logged in). */
    protected TestUser newAdmin() throws Exception {
        String email = uniqueEmail();
        Long id = register(email, PASSWORD);
        User user = userRepository.findById(id).orElseThrow();
        user.getRoles().add(roleRepository.findByName("ROLE_ADMIN").orElseThrow());
        userRepository.save(user);
        String json = loginJson(email, PASSWORD);        // the new token carries ROLE_ADMIN
        return new TestUser(id, email, JsonPath.read(json, "$.accessToken"), JsonPath.read(json, "$.refreshToken"));
    }

    /** Builds the Authorization header value: "Bearer <token>". */
    protected String bearer(String token) {
        return "Bearer " + token;
    }

    /** Adds "Authorization: Bearer <token>" to a request. */
    protected <B extends AbstractMockHttpServletRequestBuilder<B>> B auth(B request, TestUser user) {
        return request.header(HttpHeaders.AUTHORIZATION, bearer(user.accessToken()));
    }
}
