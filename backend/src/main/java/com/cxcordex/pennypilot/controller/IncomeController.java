package com.cxcordex.pennypilot.controller;

import com.cxcordex.pennypilot.dto.request.TransactionRequest;
import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.service.IncomeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/income")
@RequiredArgsConstructor
@Tag(name = "Income", description = "Income management CRUD operations")
public class IncomeController {

    private final IncomeService incomeService;

    @GetMapping
    @Operation(summary = "List authenticated user's income records")
    public ResponseEntity<List<TransactionResponse>> listIncomes(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(incomeService.listIncomes(keyword, categoryId, startDate, endDate, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an income record by ID")
    public ResponseEntity<TransactionResponse> getIncomeById(@PathVariable Long id) {
        return ResponseEntity.ok(incomeService.getIncomeById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new income record")
    public ResponseEntity<TransactionResponse> createIncome(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incomeService.createIncome(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing income record")
    public ResponseEntity<TransactionResponse> updateIncome(
            @PathVariable Long id,
            @Valid @RequestBody TransactionRequest request
    ) {
        return ResponseEntity.ok(incomeService.updateIncome(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an income record")
    public ResponseEntity<Void> deleteIncome(@PathVariable Long id) {
        incomeService.deleteIncome(id);
        return ResponseEntity.noContent().build();
    }
}
