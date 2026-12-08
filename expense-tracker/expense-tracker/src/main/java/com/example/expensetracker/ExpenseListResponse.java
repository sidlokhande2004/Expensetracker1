package com.example.expensetracker;

import java.util.List;

/** total is the sum of the returned expenses, formatted with exactly two decimals (INR). */
public record ExpenseListResponse(List<Expense> expenses, String total, String category, String currency) {
}
