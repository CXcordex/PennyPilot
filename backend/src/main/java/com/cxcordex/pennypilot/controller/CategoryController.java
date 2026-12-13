package com.cxcordex.pennypilot.controller;

import com.cxcordex.pennypilot.dto.request.CategoryRequest;
import com.cxcordex.pennypilot.dto.response.CategoryResponse;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Income and expense category management")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "List user categories, optionally filtered by type")
    public ResponseEntity<List<CategoryResponse>> getCategories(@RequestParam(required = false) CategoryType type) {
        return ResponseEntity.ok(categoryService.getCategories(type));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a category by ID")
    public ResponseEntity<CategoryResponse> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new custom category")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing category")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request
    ) {
        return ResponseEntity.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a category (with optional transaction reassignment)")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long id,
            @RequestParam(required = false) Long reassignToCategoryId
    ) {
        categoryService.deleteCategory(id, reassignToCategoryId);
        return ResponseEntity.noContent().build();
    }
}
