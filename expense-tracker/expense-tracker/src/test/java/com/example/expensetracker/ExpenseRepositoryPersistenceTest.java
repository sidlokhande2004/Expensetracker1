package com.example.expensetracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fasterxml.jackson.databind.ObjectMapper;

/** Simulates an application restart by creating a second repository on the same file. */
class ExpenseRepositoryPersistenceTest {

    @TempDir
    Path dir;

    @Test
    void dataSurvivesRestartAndDeletesArePersisted() {
        String file = dir.resolve("nested/expenses.json").toString();
        ObjectMapper mapper = new ObjectMapper();

        ExpenseRepository first = new ExpenseRepository(mapper, file);
        first.add(new Expense("1", "Lunch", new BigDecimal("100.00"), "Food", "2025-01-10"));
        first.add(new Expense("2", "Bus", new BigDecimal("50.00"), "Travel", "2025-01-10"));

        ExpenseRepository second = new ExpenseRepository(mapper, file);
        assertEquals(2, second.findAll().size());
        assertEquals(new BigDecimal("100.00"), second.findAll().get(0).amount());

        assertTrue(second.deleteById("1"));
        ExpenseRepository third = new ExpenseRepository(mapper, file);
        assertEquals(1, third.findAll().size());
        assertEquals("Bus", third.findAll().get(0).title());
    }
}
