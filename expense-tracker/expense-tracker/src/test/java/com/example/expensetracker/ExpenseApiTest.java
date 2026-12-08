package com.example.expensetracker;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseApiTest {

    private static final Path STORAGE;

    static {
        try {
            STORAGE = Files.createTempDirectory("expense-test").resolve("expenses.json");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("expense.storage.file", () -> STORAGE.toString());
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @BeforeEach
    void clearAll() throws Exception {
        MvcResult res = mvc.perform(get("/api/expenses")).andReturn();
        JsonNode list = mapper.readTree(res.getResponse().getContentAsString()).get("expenses");
        for (JsonNode e : list) {
            mvc.perform(delete("/api/expenses/" + e.get("id").asText())).andExpect(status().isNoContent());
        }
    }

    private String add(String title, String amount, String category, String date) throws Exception {
        String body = String.format(
                "{\"title\":\"%s\",\"amount\":%s,\"category\":\"%s\",\"date\":\"%s\"}",
                title, amount, category, date);
        MvcResult res = mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void acceptanceScenario() throws Exception {
        String lunch = add("Lunch", "100", "Food", "2025-01-10");
        add("Bus", "50", "Travel", "2025-01-10");
        add("Dinner", "150", "Food", "2025-01-11");

        mvc.perform(get("/api/expenses?category=All")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value("300.00")).andExpect(jsonPath("$.expenses", hasSize(3)));
        mvc.perform(get("/api/expenses?category=Food"))
                .andExpect(jsonPath("$.total").value("250.00")).andExpect(jsonPath("$.expenses", hasSize(2)));

        mvc.perform(delete("/api/expenses/" + lunch)).andExpect(status().isNoContent());

        mvc.perform(get("/api/expenses?category=Food")).andExpect(jsonPath("$.total").value("150.00"));
        mvc.perform(get("/api/expenses?category=All")).andExpect(jsonPath("$.total").value("200.00"));

        // invalid amount is rejected and totals are unchanged
        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Bad\",\"amount\":-10,\"category\":\"Food\",\"date\":\"2025-01-12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("Amount must be greater than zero."));
        mvc.perform(get("/api/expenses")).andExpect(jsonPath("$.total").value("200.00"));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        String[] bad = {
            "{\"title\":\"  \",\"amount\":10,\"category\":\"Food\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"amount\":0,\"category\":\"Food\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"amount\":\"abc\",\"category\":\"Food\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"amount\":10.999,\"category\":\"Food\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"category\":\"Food\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"amount\":10,\"category\":\"Games\",\"date\":\"2025-01-10\"}",
            "{\"title\":\"X\",\"amount\":10,\"category\":\"Food\"}",
            "{\"title\":\"X\",\"amount\":10,\"category\":\"Food\",\"date\":\"2025-02-30\"}",
            "{\"title\":\"X\",\"amount\":10,\"category\":\"Food\",\"date\":\"10/01/2025\"}",
            "not json"
        };
        for (String b : bad) {
            mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON).content(b))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", not(hasSize(0))));
        }
        mvc.perform(get("/api/expenses")).andExpect(jsonPath("$.total").value("0.00"));
    }

    @Test
    void acceptsTwoDecimalsAndDeleteUnknownIs404() throws Exception {
        add("Tea", "12.50", "Other", "2025-03-01");
        mvc.perform(get("/api/expenses?category=Other")).andExpect(jsonPath("$.total").value("12.50"));
        mvc.perform(delete("/api/expenses/does-not-exist")).andExpect(status().isNotFound());
        mvc.perform(get("/api/expenses?category=Nope")).andExpect(status().isBadRequest());
    }
}
