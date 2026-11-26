package com.winery.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

class ProductionApiTests extends ApiTestSupport {

    @Test
    void wineRecipeDeterminesLitersPerBatch() throws Exception {
        long cabernet = createGrape("Каберне", "0.7", "0", "0");
        long syrah = createGrape("Сира", "0.6", "0", "0");

        mvc.perform(postJson("/api/wines", """
                        {"name": "Кюве", "recipe": [{"grapeVarietyId": %d, "quantityKg": 100},
                                                    {"grapeVarietyId": %d, "quantityKg": 50}]}
                        """.formatted(cabernet, syrah)).with(operator()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.litersPerBatch").value(100.0))
                .andExpect(jsonPath("$.recipe[0].grapeVarietyName").value("Каберне"))
                .andExpect(jsonPath("$.recipe[1].quantityKg").value(50));
    }

    @Test
    void wineNeedsRecipeAndKeeperCannotCreateIt() throws Exception {
        long grape = createGrape("Рубин", "0.7", "0", "0");

        mvc.perform(postJson("/api/wines", """
                        {"name": "Празно", "recipe": []}
                        """).with(operator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.recipe").exists());
        mvc.perform(postJson("/api/wines", """
                        {"name": "Двойно", "recipe": [{"grapeVarietyId": %d, "quantityKg": 10},
                                                      {"grapeVarietyId": %d, "quantityKg": 20}]}
                        """.formatted(grape, grape)).with(operator()))
                .andExpect(status().isBadRequest());
        mvc.perform(postJson("/api/wines", """
                        {"name": "Чуждо", "recipe": [{"grapeVarietyId": %d, "quantityKg": 10}]}
                        """.formatted(grape)).with(keeper()))
                .andExpect(status().isForbidden());
    }

    @Test
    void productionConsumesGrapesAndFailsWithoutEnough() throws Exception {
        long grape = createGrape("Шардоне", "0.75", "0", "250");
        long wine = createWine("Шардоне резерва", grape, "100");

        mvc.perform(postJson("/api/production/batches", """
                        {"wineTypeId": %d, "batches": 2}
                        """.formatted(wine)).with(operator()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.litersProduced").value(150.0))
                .andExpect(jsonPath("$.bulkLiters").value(150.0));
        mvc.perform(get("/api/grapes/" + grape).with(operator()))
                .andExpect(jsonPath("$.quantityKg").value(50.0));

        mvc.perform(postJson("/api/production/batches", """
                        {"wineTypeId": %d, "batches": 1}
                        """.formatted(wine)).with(operator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Шардоне")));
        mvc.perform(get("/api/grapes/" + grape).with(operator()))
                .andExpect(jsonPath("$.quantityKg").value(50.0));
    }

    @Test
    void bottlingSuggestionIsOptimalAndBottlingMovesStock() throws Exception {
        long grape = createGrape("Мускат", "0.7", "0", "100");
        long wine = createWine("Мускат десертно", grape, "100");
        mvc.perform(postJson("/api/production/batches", """
                {"wineTypeId": %d, "batches": 1}
                """.formatted(wine)).with(operator())).andExpect(status().isCreated());

        String bottles = mvc.perform(get("/api/bottles").with(operator()))
                .andReturn().getResponse().getContentAsString();
        long bottle750 = ((Number) JsonPath.read(bottles, "$[0].id")).longValue();
        int stockBefore = JsonPath.read(bottles, "$[0].quantity");
        mvc.perform(postJson("/api/bottles/" + bottle750 + "/stock", """
                {"quantity": 200}
                """).with(keeper())).andExpect(status().isOk());

        mvc.perform(postJson("/api/production/bottling/suggestion", """
                        {"wineTypeId": %d, "liters": 70}
                        """.formatted(wine)).with(operator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filledMl").value(69750))
                .andExpect(jsonPath("$.leftoverMl").value(250))
                .andExpect(jsonPath("$.bottles[0].volumeMl").value(750))
                .andExpect(jsonPath("$.bottles[0].count").value(93));

        mvc.perform(postJson("/api/production/bottling", """
                        {"wineTypeId": %d, "bottles": [{"bottleTypeId": %d, "count": 93}]}
                        """.formatted(wine, bottle750)).with(operator()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[?(@.wineTypeId == %d)].quantity".formatted(wine)).value(93))
                .andExpect(jsonPath("$[?(@.wineTypeId == %d)].bottleTypeVolumeMl".formatted(wine)).value(750));

        mvc.perform(get("/api/wines/" + wine).with(operator()))
                .andExpect(jsonPath("$.bulkLiters").value(0.25));
        mvc.perform(get("/api/bottles").with(operator()))
                .andExpect(jsonPath("$[0].quantity").value(stockBefore + 200 - 93));
    }

    @Test
    void bottlingBeyondWineOrBottleStockIsRejected() throws Exception {
        long grape = createGrape("Димят", "0.7", "0", "100");
        long wine = createWine("Димят трапезно", grape, "100");
        mvc.perform(postJson("/api/production/batches", """
                {"wineTypeId": %d, "batches": 1}
                """.formatted(wine)).with(operator())).andExpect(status().isCreated());
        String bottles = mvc.perform(get("/api/bottles").with(operator()))
                .andReturn().getResponse().getContentAsString();
        long bottle750 = ((Number) JsonPath.read(bottles, "$[0].id")).longValue();
        int stock = JsonPath.read(bottles, "$[0].quantity");

        mvc.perform(postJson("/api/production/bottling", """
                        {"wineTypeId": %d, "bottles": [{"bottleTypeId": %d, "count": %d}]}
                        """.formatted(wine, bottle750, stock + 1)).with(operator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("750")));

        mvc.perform(postJson("/api/bottles/" + bottle750 + "/stock", """
                {"quantity": 500}
                """).with(keeper())).andExpect(status().isOk());
        mvc.perform(postJson("/api/production/bottling", """
                        {"wineTypeId": %d, "bottles": [{"bottleTypeId": %d, "count": 94}]}
                        """.formatted(wine, bottle750)).with(operator()))
                .andExpect(status().isBadRequest());
        mvc.perform(postJson("/api/production/bottling/suggestion", """
                        {"wineTypeId": %d, "liters": 71}
                        """.formatted(wine)).with(operator()))
                .andExpect(status().isBadRequest());
        mvc.perform(postJson("/api/production/batches", """
                        {"wineTypeId": 999999, "batches": 1}
                        """).with(operator()))
                .andExpect(status().isNotFound());
    }
}
