package com.cxcordex.pennypilot.repository;

import com.cxcordex.pennypilot.entity.ExpenseEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<ExpenseEntity, Long>, JpaSpecificationExecutor<ExpenseEntity> {

    @EntityGraph(attributePaths = {"category"})
    Optional<ExpenseEntity> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"category"})
    List<ExpenseEntity> findAllByUserId(Long userId, Sort sort);

    @EntityGraph(attributePaths = {"category"})
    List<ExpenseEntity> findTop5ByUserIdOrderByDateDescCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"category"})
    List<ExpenseEntity> findAllByUserIdAndDateBetweenOrderByDateAsc(Long userId, LocalDate startDate, LocalDate endDate);

    boolean existsByCategoryIdAndUserId(Long categoryId, Long userId);

    long countByCategoryIdAndUserId(Long categoryId, Long userId);

    @Modifying
    @Query("UPDATE ExpenseEntity e SET e.category = (SELECT c FROM CategoryEntity c WHERE c.id = :targetCategoryId AND c.user.id = :userId) WHERE e.category.id = :sourceCategoryId AND e.user.id = :userId")
    int reassignCategory(@Param("userId") Long userId, @Param("sourceCategoryId") Long sourceCategoryId, @Param("targetCategoryId") Long targetCategoryId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM ExpenseEntity e WHERE e.user.id = :userId")
    BigDecimal sumAmountByUserId(@Param("userId") Long userId);

    @Query("SELECT e.category.id, e.category.name, e.category.icon, COALESCE(SUM(e.amount), 0), COUNT(e) " +
           "FROM ExpenseEntity e WHERE e.user.id = :userId GROUP BY e.category.id, e.category.name, e.category.icon ORDER BY SUM(e.amount) DESC")
    List<Object[]> sumByCategoryForUser(@Param("userId") Long userId);
}
