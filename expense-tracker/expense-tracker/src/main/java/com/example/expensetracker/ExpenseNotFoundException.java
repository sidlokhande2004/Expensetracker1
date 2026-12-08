package com.example.expensetracker;

public class ExpenseNotFoundException extends RuntimeException {
    public ExpenseNotFoundException(String id) {
        super("Expense not found: " + id);
    }
}
