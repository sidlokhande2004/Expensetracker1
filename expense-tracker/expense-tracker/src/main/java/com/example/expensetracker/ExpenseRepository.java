package com.example.expensetracker;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JSON-file persistence. All expenses are kept in memory and the whole file is
 * rewritten (temp file + move) after every change, so a crash cannot leave a half-written file.
 * Methods are synchronized, which is enough for this single-instance app.
 */
@Repository
public class ExpenseRepository {

    private static final TypeReference<List<Expense>> LIST_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper mapper;
    private final Path file;
    private final List<Expense> expenses = new ArrayList<>();

    public ExpenseRepository(ObjectMapper mapper,
                             @Value("${expense.storage.file:data/expenses.json}") String filePath) {
        this.mapper = mapper;
        this.file = Path.of(filePath).toAbsolutePath();
        load();
    }

    private void load() {
        try {
            if (Files.exists(file) && Files.size(file) > 0) {
                expenses.addAll(mapper.readValue(file.toFile(), LIST_TYPE));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read storage file " + file, e);
        }
    }

    private void save() {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), expenses);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write storage file " + file, e);
        }
    }

    public synchronized List<Expense> findAll() {
        return new ArrayList<>(expenses);
    }

    public synchronized Expense add(Expense expense) {
        expenses.add(expense);
        try {
            save();
        } catch (RuntimeException e) {
            expenses.remove(expense); // keep memory consistent with disk
            throw e;
        }
        return expense;
    }

    /** @return true if an expense was removed */
    public synchronized boolean deleteById(String id) {
        for (int i = 0; i < expenses.size(); i++) {
            if (expenses.get(i).id().equals(id)) {
                Expense removed = expenses.remove(i);
                try {
                    save();
                } catch (RuntimeException e) {
                    expenses.add(i, removed);
                    throw e;
                }
                return true;
            }
        }
        return false;
    }
}
