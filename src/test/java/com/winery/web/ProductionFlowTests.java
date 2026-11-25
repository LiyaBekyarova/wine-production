package com.winery.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.winery.model.BottleType;
import com.winery.model.GrapeVariety;
import com.winery.model.WineType;
import com.winery.service.ProductionService;
import com.winery.service.WarehouseService;
import com.winery.service.WineService;

@SpringBootTest
@Transactional
class ProductionFlowTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private WarehouseService warehouse;

    @Autowired
    private WineService wines;

    @Autowired
    private ProductionService production;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void fromGrapeIntakeToBottledWine() throws Exception {
        UserRequestPostProcessor keeper = user("keeper").roles("WAREHOUSE_KEEPER");
        UserRequestPostProcessor operator = user("operator").roles("OPERATOR");

        mvc.perform(post("/warehouse/grapes").with(keeper).with(csrf())
                        .param("name", "Поток Мерло").param("category", "RED")
                        .param("yieldLitersPerKg", "0.7").param("criticalMinimumKg", "50")
                        .param("initialKg", "100"))
                .andExpect(flash().attributeExists("success"));
        GrapeVariety grape = warehouse.listGrapes().stream()
                .filter(g -> g.getName().equals("Поток Мерло")).findFirst().orElseThrow();
        BottleType bottle750 = warehouse.listBottles().get(0);
        mvc.perform(post("/warehouse/bottles/" + bottle750.getId() + "/stock").with(keeper).with(csrf())
                        .param("quantity", "200"))
                .andExpect(flash().attributeExists("success"));

        mvc.perform(post("/wines").with(operator).with(csrf())
                        .param("name", "Поток вино").param("kg_" + grape.getId(), "100"))
                .andExpect(flash().attributeExists("success"));
        WineType wine = wines.list().stream()
                .filter(w -> w.getName().equals("Поток вино")).findFirst().orElseThrow();

        mvc.perform(post("/production/produce").with(operator).with(csrf())
                        .param("wineTypeId", wine.getId().toString()).param("batches", "1"))
                .andExpect(flash().attributeExists("success"));
        assertThat(wine.getBulkLiters()).isEqualByComparingTo("70");

        mvc.perform(post("/production/bottling/suggest").with(operator).with(csrf())
                        .param("wineTypeId", wine.getId().toString()).param("liters", "70"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("69750 ml")))
                .andExpect(content().string(Matchers.containsString("250 ml")));

        mvc.perform(post("/production/bottling").with(operator).with(csrf())
                        .param("wineTypeId", wine.getId().toString())
                        .param("count_" + bottle750.getId(), "93"))
                .andExpect(flash().attributeExists("success"));
        assertThat(wine.getBulkLiters()).isEqualByComparingTo("0.25");
        assertThat(bottle750.getQuantity()).isEqualTo(107);
        assertThat(production.listBottledStock()).anyMatch(s -> s.getWineType().equals(wine)
                && s.getQuantity() == 93);

        mvc.perform(get("/notifications").with(operator))
                .andExpect(content().string(Matchers.containsString("Грозде Поток Мерло")));
        mvc.perform(get("/reports").param("type", "BOTTLED_WINE").with(keeper))
                .andExpect(content().string(Matchers.containsString("Поток вино, 750 ml")));
        mvc.perform(get("/warehouse").with(keeper)).andExpect(status().isOk());
        mvc.perform(get("/wines").with(operator)).andExpect(status().isOk());
        mvc.perform(get("/production").with(operator)).andExpect(status().isOk());
    }

    @Test
    void businessErrorsAreShownToTheUser() throws Exception {
        mvc.perform(post("/warehouse/grapes").with(user("keeper").roles("WAREHOUSE_KEEPER")).with(csrf())
                        .param("name", " ").param("category", "WHITE")
                        .param("yieldLitersPerKg", "0.7").param("criticalMinimumKg", "0").param("initialKg", "0"))
                .andExpect(flash().attributeExists("error"));
    }
}
