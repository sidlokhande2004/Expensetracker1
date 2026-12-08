package com.example.expensetracker;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    /** GET /api/expenses?category=All|Food|Travel|Other */
    @GetMapping
    public ExpenseListResponse list(@RequestParam(required = false) String category) {
        return service.list(category);
    }

    /** POST /api/expenses */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Expense create(@RequestBody ExpenseRequest request) {
        return service.create(request);
    }

    /** DELETE /api/expenses/{id} */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
