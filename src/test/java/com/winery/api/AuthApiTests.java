package com.winery.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

class AuthApiTests extends ApiTestSupport {

    @Test
    void loginReturnsTokenThatGrantsAccess() throws Exception {
        String token = login("admin", "admin");

        mvc.perform(get("/api/grapes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem("admin")))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void loginResponseListsRoles() throws Exception {
        mvc.perform(postJson("/api/auth/login", """
                        {"username": "admin", "password": "admin"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.name").value("Administrator"))
                .andExpect(jsonPath("$.roles", contains("ROLE_ADMIN")));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(postJson("/api/auth/login", """
                        {"username": "admin", "password": "wrong"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void blankCredentialsFailValidation() throws Exception {
        mvc.perform(postJson("/api/auth/login", """
                        {"username": "", "password": ""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void requestsWithoutOrWithInvalidTokenAreUnauthorized() throws Exception {
        mvc.perform(get("/api/grapes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/grapes").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCreatesOperatorWhoCanLogInButNotManageUsers() throws Exception {
        String adminToken = login("admin", "admin");
        mvc.perform(postJson("/api/admin/users", """
                        {"name": "Ivan Petrov", "username": "ivan", "email": "ivan@winery.local",
                         "password": "secret1", "role": "OPERATOR"}
                        """).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleNames", contains("ROLE_OPERATOR")))
                .andExpect(jsonPath("$.password").doesNotExist());

        String operatorToken = login("ivan", "secret1");
        mvc.perform(get("/api/wines").header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotCreateAnotherAdminOrDuplicateUsername() throws Exception {
        mvc.perform(postJson("/api/admin/users", """
                        {"name": "Boss", "username": "boss", "email": "boss@winery.local",
                         "password": "secret1", "role": "ADMIN"}
                        """).with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.role").exists());

        mvc.perform(postJson("/api/admin/users", """
                        {"name": "Second Admin", "username": "admin", "email": "other@winery.local",
                         "password": "secret1", "role": "OPERATOR"}
                        """).with(admin()))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/admin/users").with(admin()))
                .andExpect(jsonPath("$[*].username", not(hasItem("boss"))));
    }

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(postJson("/api/auth/login", """
                        {"username": "%s", "password": "%s"}
                        """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}
