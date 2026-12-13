package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.request.TransactionRequest;
import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.entity.CategoryEntity;
import com.cxcordex.pennypilot.entity.ExpenseEntity;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.enums.CategoryType;
import com.cxcordex.pennypilot.exception.BadRequestException;
import com.cxcordex.pennypilot.exception.ResourceNotFoundException;
import com.cxcordex.pennypilot.mapper.EntityMapper;
import com.cxcordex.pennypilot.repository.ExpenseRepository;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("date", "amount", "name", "createdAt");

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public List<TransactionResponse> listExpenses(
            String keyword,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            String sortBy,
            String sortDir
    ) {
        Long userId = securityUtils.getCurrentUserId();
        validateDateRange(startDate, endDate);
        Sort sort = buildSort(sortBy, sortDir);
        Specification<ExpenseEntity> spec = buildSpec(userId, keyword, categoryId, startDate, endDate, null, null);
        return expenseRepository.findAll(spec, sort).stream()
                .map(mapper::toExpenseResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse getExpenseById(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        ExpenseEntity entity = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found."));
        return mapper.toExpenseResponse(entity);
    }

    @Transactional
    public TransactionResponse createExpense(TransactionRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        CategoryEntity category = categoryService.getOwnedCategoryForType(
                request.getCategoryId(), userId, CategoryType.EXPENSE);

        ExpenseEntity entity = ExpenseEntity.builder()
                .user(user)
                .category(category)
                .name(request.getName().trim())
                .amount(request.getAmount())
                .date(request.getDate())
                .description(normalizeDescription(request.getDescription()))
                .build();

        return mapper.toExpenseResponse(expenseRepository.save(entity));
    }

    @Transactional
    public TransactionResponse updateExpense(Long id, TransactionRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        ExpenseEntity entity = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found."));

        CategoryEntity category = categoryService.getOwnedCategoryForType(
                request.getCategoryId(), userId, CategoryType.EXPENSE);

        entity.setCategory(category);
        entity.setName(request.getName().trim());
        entity.setAmount(request.getAmount());
        entity.setDate(request.getDate());
        entity.setDescription(normalizeDescription(request.getDescription()));

        return mapper.toExpenseResponse(expenseRepository.save(entity));
    }

    @Transactional
    public void deleteExpense(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        ExpenseEntity entity = expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found."));
        expenseRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> findMatchingForUser(
            Long userId,
            String keyword,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount
    ) {
        Specification<ExpenseEntity> spec = buildSpec(userId, keyword, categoryId, startDate, endDate, minAmount, maxAmount);
        return expenseRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "date", "createdAt")).stream()
                .map(mapper::toExpenseResponse)
                .toList();
    }

    private Specification<ExpenseEntity> buildSpec(
            Long userId,
            String keyword,
            Long categoryId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount
    ) {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("category");
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("user").get("id"), userId));

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), endDate));
            }
            if (minAmount != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
            }
            if (maxAmount != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("amount"), maxAmount));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Sort buildSort(String sortBy, String sortDir) {
        String field = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "date";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field).and(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("Start date cannot be after end date.");
        }
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
