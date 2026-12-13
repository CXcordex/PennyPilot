package com.cxcordex.pennypilot.mapper;

import com.cxcordex.pennypilot.dto.response.CategoryResponse;
import com.cxcordex.pennypilot.dto.response.TransactionResponse;
import com.cxcordex.pennypilot.dto.response.UserProfileResponse;
import com.cxcordex.pennypilot.entity.CategoryEntity;
import com.cxcordex.pennypilot.entity.ExpenseEntity;
import com.cxcordex.pennypilot.entity.IncomeEntity;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.enums.CategoryType;
import org.springframework.stereotype.Component;

@Component
public class EntityMapper {

    public UserProfileResponse toUserProfileResponse(UserEntity user) {
        boolean hasImage = user.getProfileImage() != null && user.getProfileImage().length > 0;
        long version = user.getUpdatedAt() != null ? user.getUpdatedAt().toEpochMilli() : 0L;
        return UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .emailVerified(user.isEmailVerified())
                .hasProfileImage(hasImage)
                .profileImageUrl(hasImage ? "/api/v1/profile/photo?v=" + version : null)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    public CategoryResponse toCategoryResponse(CategoryEntity category, long transactionCount) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .type(category.getType())
                .icon(category.getIcon())
                .transactionCount(transactionCount)
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }

    public TransactionResponse toIncomeResponse(IncomeEntity income) {
        return TransactionResponse.builder()
                .id(income.getId())
                .type(CategoryType.INCOME)
                .name(income.getName())
                .amount(income.getAmount())
                .date(income.getDate())
                .description(income.getDescription())
                .categoryId(income.getCategory().getId())
                .categoryName(income.getCategory().getName())
                .categoryIcon(income.getCategory().getIcon())
                .createdAt(income.getCreatedAt())
                .updatedAt(income.getUpdatedAt())
                .build();
    }

    public TransactionResponse toExpenseResponse(ExpenseEntity expense) {
        return TransactionResponse.builder()
                .id(expense.getId())
                .type(CategoryType.EXPENSE)
                .name(expense.getName())
                .amount(expense.getAmount())
                .date(expense.getDate())
                .description(expense.getDescription())
                .categoryId(expense.getCategory().getId())
                .categoryName(expense.getCategory().getName())
                .categoryIcon(expense.getCategory().getIcon())
                .createdAt(expense.getCreatedAt())
                .updatedAt(expense.getUpdatedAt())
                .build();
    }
}
