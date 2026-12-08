package com.example.expensetracker;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Raw create request. Amount is a JsonNode so that both 100 and "100" are accepted
 * and invalid values (e.g. "abc") can be reported with a clear validation message.
 */
public record ExpenseRequest(String title, JsonNode amount, String category, String date) {
}
