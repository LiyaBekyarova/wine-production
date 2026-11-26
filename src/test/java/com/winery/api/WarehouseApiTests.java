package com.winery.api;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

class WarehouseApiTests extends ApiTestSupport {

    @Test
    void keeperRegistersGrapeAndAddsStock() throws Exception {
        long id = createGrape("Мерло", "0.7", "100", "500");

        mvc.perform(postJson("/api/grapes/" + id + "/stock", """
                        {"quantityKg": 250.5}
                        """).with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityKg").value(750.5));

        mvc.perform(get("/api/grapes/" + id).with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Мерло"))
                .andExpect(jsonPath("$.category").value("RED"))
                .andExpect(jsonPath("$.quantityKg").value(750.5));
    }

    @Test
    void keeperUpdatesYieldAndCriticalMinimum() throws Exception {
        long id = createGrape("Мавруд", "0.7", "100", "0");

        mvc.perform(putJson("/api/grapes/" + id, """
                        {"wineYieldLitersPerKg": 0.65, "criticalMinimumKg": 300}
                        """).with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wineYieldLitersPerKg").value(0.65))
                .andExpect(jsonPath("$.criticalMinimumKg").value(300));
    }

    @Test
    void duplicateGrapeNameIsRejected() throws Exception {
        createGrape("Гъмза", "0.7", "0", "0");

        mvc.perform(postJson("/api/grapes", """
                        {"name": "гъмза", "category": "RED", "wineYieldLitersPerKg": 0.7,
                         "criticalMinimumKg": 0, "quantityKg": 0}
                        """).with(keeper()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void invalidGrapeDataReportsEveryField() throws Exception {
        mvc.perform(postJson("/api/grapes", """
                        {"name": " ", "wineYieldLitersPerKg": 0, "criticalMinimumKg": -1, "quantityKg": -5}
                        """).with(keeper()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.category").exists())
                .andExpect(jsonPath("$.fieldErrors.wineYieldLitersPerKg").exists())
                .andExpect(jsonPath("$.fieldErrors.criticalMinimumKg").exists())
                .andExpect(jsonPath("$.fieldErrors.quantityKg").exists());
    }

    @Test
    void unknownGrapeReturnsNotFound() throws Exception {
        mvc.perform(get("/api/grapes/999999").with(keeper()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Grape variety with id 999999 not found"));
    }

    @Test
    void operatorCannotChangeWarehouse() throws Exception {
        mvc.perform(postJson("/api/grapes", """
                        {"name": "Памид", "category": "RED", "wineYieldLitersPerKg": 0.7,
                         "criticalMinimumKg": 0, "quantityKg": 0}
                        """).with(operator()))
                .andExpect(status().isForbidden());
    }

    @Test
    void fourBottleTypesExistAndKeeperManagesThem() throws Exception {
        String body = mvc.perform(get("/api/bottles").with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].volumeMl", contains(750, 375, 200, 187)))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$[0].id")).longValue();
        int before = JsonPath.read(body, "$[0].quantity");

        mvc.perform(postJson("/api/bottles/" + id + "/stock", """
                        {"quantity": 120}
                        """).with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(before + 120));
        mvc.perform(putJson("/api/bottles/" + id + "/minimum", """
                        {"criticalMinimum": 40}
                        """).with(keeper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criticalMinimum").value(40));
        mvc.perform(postJson("/api/bottles/" + id + "/stock", """
                        {"quantity": 0}
                        """).with(keeper()))
                .andExpect(status().isBadRequest());
    }
}
