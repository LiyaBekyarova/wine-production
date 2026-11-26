package com.winery.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@Transactional
abstract class ApiTestSupport {

    @Autowired
    private WebApplicationContext context;

    protected MockMvc mvc;

    @BeforeEach
    void setUpMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    protected static RequestPostProcessor admin() {
        return user("admin").roles("ADMIN");
    }

    protected static RequestPostProcessor operator() {
        return user("operator").roles("OPERATOR");
    }

    protected static RequestPostProcessor keeper() {
        return user("keeper").roles("WAREHOUSE_KEEPER");
    }

    protected static MockHttpServletRequestBuilder postJson(String url, String json) {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected static MockHttpServletRequestBuilder putJson(String url, String json) {
        return put(url).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected long createGrape(String name, String yield, String minimumKg, String quantityKg) throws Exception {
        String body = mvc.perform(postJson("/api/grapes", """
                        {"name": "%s", "category": "RED", "wineYieldLitersPerKg": %s,
                         "criticalMinimumKg": %s, "quantityKg": %s}
                        """.formatted(name, yield, minimumKg, quantityKg)).with(keeper()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    protected long createWine(String name, long grapeVarietyId, String quantityKg) throws Exception {
        String body = mvc.perform(postJson("/api/wines", """
                        {"name": "%s", "recipe": [{"grapeVarietyId": %d, "quantityKg": %s}]}
                        """.formatted(name, grapeVarietyId, quantityKg)).with(operator()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
