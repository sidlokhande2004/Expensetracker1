package com.example.expensetracker;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

@Service
public class ExpenseService {

    static final int MAX_TITLE_LENGTH = 100;
    static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private final ExpenseRepository repository;

    public ExpenseService(ExpenseRepository repository) {
        this.repository = repository;
    }

    public ExpenseListResponse list(String categoryFilter) {
        String filterLabel = null;
        if (categoryFilter != null && !categoryFilter.isBlank() && !categoryFilter.equalsIgnoreCase("All")) {
            Optional<Category> c = Category.fromLabel(categoryFilter);
            if (c.isEmpty()) {
                throw new ValidationException(List.of("Category filter must be one of All, Food, Travel, Other."));
            }
            filterLabel = c.get().label();
        }

        List<Expense> visible = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Expense e : repository.findAll()) {
            if (filterLabel == null || e.category().equals(filterLabel)) {
                visible.add(e);
                total = total.add(e.amount());
            }
        }
        return new ExpenseListResponse(visible, total.setScale(2).toPlainString(),
                filterLabel == null ? "All" : filterLabel, "INR");
    }

    public Expense create(ExpenseRequest request) {
        if (request == null) {
            throw new ValidationException(List.of("Request body is required."));
        }
        List<String> errors = new ArrayList<>();

        String title = request.title() == null ? "" : request.title().trim();
        if (title.isEmpty()) {
            errors.add("Title must not be blank.");
        } else if (title.length() > MAX_TITLE_LENGTH) {
            errors.add("Title must be at most " + MAX_TITLE_LENGTH + " characters.");
        }

        BigDecimal amount = parseAmount(request.amount(), errors);

        Optional<Category> category = Category.fromLabel(request.category());
        if (category.isEmpty()) {
            errors.add("Category must be one of Food, Travel, Other.");
        }

        String date = request.date() == null ? "" : request.date().trim();
        if (date.isEmpty()) {
            errors.add("Date is required (YYYY-MM-DD).");
        } else if (!isValidDate(date)) {
            errors.add("Date must be a real calendar date in YYYY-MM-DD format.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Expense expense = new Expense(UUID.randomUUID().toString(), title, amount,
                category.get().label(), date);
        return repository.add(expense);
    }

    public void delete(String id) {
        if (!repository.deleteById(id)) {
            throw new ExpenseNotFoundException(id);
        }
    }

    private BigDecimal parseAmount(JsonNode node, List<String> errors) {
        if (node == null || node.isNull()) {
            errors.add("Amount is required.");
            return null;
        }
        if (!node.isNumber() && !node.isTextual()) {
            errors.add("Amount must be a number.");
            return null;
        }
        String text = node.asText().trim();
        if (text.isEmpty()) {
            errors.add("Amount is required.");
            return null;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text);
        } catch (NumberFormatException e) {
            errors.add("Amount must be a valid number.");
            return null;
        }
        if (value.signum() <= 0) {
            errors.add("Amount must be greater than zero.");
            return null;
        }
        if (value.stripTrailingZeros().scale() > 2) {
            errors.add("Amount can have at most two decimal places.");
            return null;
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            errors.add("Amount is too large (maximum " + MAX_AMOUNT.toPlainString() + ").");
            return null;
        }
        return value.setScale(2);
    }

    private boolean isValidDate(String date) {
        if (!DATE_PATTERN.matcher(date).matches()) {
            return false;
        }
        try {
            LocalDate.parse(date); // ISO_LOCAL_DATE, rejects e.g. 2025-02-30
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
