package com.winery.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.winery.model.Role;
import com.winery.repository.UserRepository;

@SpringBootTest
class AccessControlTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository users;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().is3xxRedirection());
    }

    @Test
    void operatorCannotOpenUserManagement() throws Exception {
        mvc.perform(get("/admin/users").with(user("op").roles("OPERATOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rolesSeeOnlyTheirModules() throws Exception {
        mvc.perform(get("/warehouse").with(user("op").roles("OPERATOR"))).andExpect(status().isForbidden());
        mvc.perform(get("/production").with(user("wk").roles("WAREHOUSE_KEEPER"))).andExpect(status().isForbidden());
        mvc.perform(get("/wines").with(user("wk").roles("WAREHOUSE_KEEPER"))).andExpect(status().isForbidden());

        mvc.perform(get("/warehouse").with(user("wk").roles("WAREHOUSE_KEEPER"))).andExpect(status().isOk());
        mvc.perform(get("/wines").with(user("op").roles("OPERATOR"))).andExpect(status().isOk());
        mvc.perform(get("/production").with(user("op").roles("OPERATOR"))).andExpect(status().isOk());
        for (String role : new String[] {"ADMIN", "OPERATOR", "WAREHOUSE_KEEPER"}) {
            mvc.perform(get("/").with(user("u").roles(role))).andExpect(status().isOk());
            mvc.perform(get("/reports").with(user("u").roles(role))).andExpect(status().isOk());
            mvc.perform(get("/notifications").with(user("u").roles(role))).andExpect(status().isOk());
        }
    }

    @Test
    void adminCreatesOperator() throws Exception {
        mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("username", "ivan")
                        .param("fullName", "Иван Иванов")
                        .param("password", "secret1")
                        .param("role", "OPERATOR"))
                .andExpect(redirectedUrl("/admin/users"));

        assertThat(users.findByUsername("ivan")).get()
                .satisfies(u -> assertThat(u.getRole()).isEqualTo(Role.OPERATOR));
    }

    @Test
    void adminCannotCreateAnotherAdmin() throws Exception {
        mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("username", "boss")
                        .param("fullName", "Втори админ")
                        .param("password", "secret1")
                        .param("role", "ADMIN"))
                .andExpect(status().isOk());

        assertThat(users.existsByUsername("boss")).isFalse();
    }
}
