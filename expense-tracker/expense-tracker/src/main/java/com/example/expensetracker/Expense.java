package com.example.expensetracker;

import java.math.BigDecimal;

/** A stored expense. Date is kept as a YYYY-MM-DD string, category as its label (Food/Travel/Other). */
public record Expense(String id, String title, BigDecimal amount, String category, String date) {
}
