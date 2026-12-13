package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.request.CategoryRequest;
import com.cxcordex.pennypilot.dto.response.CategoryResponse;
import com.cxcordex.pennypilot.entity.CategoryEntity;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.exception.BadRequestException;
import com.cxcordex.pennypilot.exception.DuplicateResourceException;
import com.cxcordex.pennypilot.exception.ResourceNotFoundException;
import com.cxcordex.pennypilot.mapper.EntityMapper;
import com.cxcordex.pennypilot.repository.CategoryRepository;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.IncomeRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional
    public void seedDefaultCategories(UserEntity user) {
        List<CategoryEntity> defaults = new ArrayList<>();
        defaults.add(buildDefault(user, "Salary", CategoryType.INCOME, "💼"));
        defaults.add(buildDefault(user, "Business", CategoryType.INCOME, "🏢"));
        defaults.add(buildDefault(user, "Freelancing", CategoryType.INCOME, "💻"));
        defaults.add(buildDefault(user, "Investments", CategoryType.INCOME, "📈"));
        defaults.add(buildDefault(user, "Gifts", CategoryType.INCOME, "🎁"));
        defaults.add(buildDefault(user, "Other Income", CategoryType.INCOME, "💰"));

        defaults.add(buildDefault(user, "Food", CategoryType.EXPENSE, "🍽️"));
        defaults.add(buildDefault(user, "Groceries", CategoryType.EXPENSE, "🛒"));
        defaults.add(buildDefault(user, "Rent", CategoryType.EXPENSE, "🏠"));
        defaults.add(buildDefault(user, "Transportation", CategoryType.EXPENSE, "🚗"));
        defaults.add(buildDefault(user, "Education", CategoryType.EXPENSE, "📚"));
        defaults.add(buildDefault(user, "Healthcare", CategoryType.EXPENSE, "🏥"));
        defaults.add(buildDefault(user, "Shopping", CategoryType.EXPENSE, "🛍️"));
        defaults.add(buildDefault(user, "Entertainment", CategoryType.EXPENSE, "🎬"));
        defaults.add(buildDefault(user, "Utilities", CategoryType.EXPENSE, "⚡"));
        defaults.add(buildDefault(user, "Other Expenses", CategoryType.EXPENSE, "🧾"));

        for (CategoryEntity cat : defaults) {
            if (!categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(user.getId(), cat.getName(), cat.getType())) {
                categoryRepository.save(cat);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(CategoryType type) {
        Long userId = securityUtils.getCurrentUserId();
        List<CategoryEntity> categories = type == null
                ? categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                : categoryRepository.findAllByUserIdAndTypeOrderByNameAsc(userId, type);

        return categories.stream()
                .map(c -> mapper.toCategoryResponse(c, countTransactions(userId, c)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        CategoryEntity category = getOwnedCategory(id, userId);
        return mapper.toCategoryResponse(category, countTransactions(userId, category));
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, trimmedName, request.getType())) {
            throw new DuplicateResourceException(
                    "Category '" + trimmedName + "' already exists for " + request.getType().name().toLowerCase() + ".");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        CategoryEntity saved = categoryRepository.save(CategoryEntity.builder()
                .user(user)
                .name(trimmedName)
                .type(request.getType())
                .icon(request.getIcon().trim())
                .build());

        return mapper.toCategoryResponse(saved, 0L);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        CategoryEntity existing = getOwnedCategory(id, userId);
        String trimmedName = request.getName().trim();

        if (existing.getType() != request.getType()) {
            long linkedCount = countTransactions(userId, existing);
            if (linkedCount > 0) {
                throw new BadRequestException(
                        "Cannot change category type because " + linkedCount + " transaction(s) reference this category.");
            }
        }

        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndTypeAndIdNot(userId, trimmedName, request.getType(), id)) {
            throw new DuplicateResourceException(
                    "Category '" + trimmedName + "' already exists for " + request.getType().name().toLowerCase() + ".");
        }

        existing.setName(trimmedName);
        existing.setType(request.getType());
        existing.setIcon(request.getIcon().trim());
        CategoryEntity updated = categoryRepository.save(existing);

        return mapper.toCategoryResponse(updated, countTransactions(userId, updated));
    }

    @Transactional
    public void deleteCategory(Long id, Long reassignToCategoryId) {
        Long userId = securityUtils.getCurrentUserId();
        CategoryEntity category = getOwnedCategory(id, userId);
        long linkedCount = countTransactions(userId, category);

        if (linkedCount > 0) {
            if (reassignToCategoryId == null) {
                throw new BadRequestException(
                        "Cannot delete category with " + linkedCount + " linked transaction(s). Select a target category to reassign them first.");
            }
            if (reassignToCategoryId.equals(id)) {
                throw new BadRequestException("Target category for reassignment must be different from the deleted category.");
            }
            CategoryEntity target = getOwnedCategory(reassignToCategoryId, userId);
            if (target.getType() != category.getType()) {
                throw new BadRequestException("Reassignment target category must be of type " + category.getType() + ".");
            }

            if (category.getType() == CategoryType.INCOME) {
                incomeRepository.reassignCategory(userId, id, reassignToCategoryId);
            } else {
                expenseRepository.reassignCategory(userId, id, reassignToCategoryId);
            }
        }

        categoryRepository.delete(category);
    }

    public CategoryEntity getOwnedCategoryForType(Long categoryId, Long userId, CategoryType expectedType) {
        CategoryEntity category = getOwnedCategory(categoryId, userId);
        if (category.getType() != expectedType) {
            throw new BadRequestException(
                    "Selected category '" + category.getName() + "' is an " + category.getType().name().toLowerCase()
                            + " category and cannot be used for " + expectedType.name().toLowerCase() + ".");
        }
        return category;
    }

    private CategoryEntity getOwnedCategory(Long id, Long userId) {
        return categoryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
    }

    private long countTransactions(Long userId, CategoryEntity category) {
        if (category.getType() == CategoryType.INCOME) {
            return incomeRepository.countByCategoryIdAndUserId(category.getId(), userId);
        }
        return expenseRepository.countByCategoryIdAndUserId(category.getId(), userId);
    }

    private CategoryEntity buildDefault(UserEntity user, String name, CategoryType type, String icon) {
        return CategoryEntity.builder()
                .user(user)
                .name(name)
                .type(type)
                .icon(icon)
                .build();
    }
}
