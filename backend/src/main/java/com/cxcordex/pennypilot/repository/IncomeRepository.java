package com.cxcordex.pennypilot.repository;

import com.cxcordex.pennypilot.entity.IncomeEntity;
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

public interface IncomeRepository extends JpaRepository<IncomeEntity, Long>, JpaSpecificationExecutor<IncomeEntity> {

    @EntityGraph(attributePaths = {"category"})
    Optional<IncomeEntity> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"category"})
    List<IncomeEntity> findAllByUserId(Long userId, Sort sort);

    @EntityGraph(attributePaths = {"category"})
    List<IncomeEntity> findTop5ByUserIdOrderByDateDescCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"category"})
    List<IncomeEntity> findAllByUserIdAndDateBetweenOrderByDateAsc(Long userId, LocalDate startDate, LocalDate endDate);

    boolean existsByCategoryIdAndUserId(Long categoryId, Long userId);

    long countByCategoryIdAndUserId(Long categoryId, Long userId);

    @Modifying
    @Query("UPDATE IncomeEntity i SET i.category = (SELECT c FROM CategoryEntity c WHERE c.id = :targetCategoryId AND c.user.id = :userId) WHERE i.category.id = :sourceCategoryId AND i.user.id = :userId")
    int reassignCategory(@Param("userId") Long userId, @Param("sourceCategoryId") Long sourceCategoryId, @Param("targetCategoryId") Long targetCategoryId);

    @Query("SELECT COALESCE(SUM(i.amount), 0) FROM IncomeEntity i WHERE i.user.id = :userId")
    BigDecimal sumAmountByUserId(@Param("userId") Long userId);

    @Query("SELECT i.category.id, i.category.name, i.category.icon, COALESCE(SUM(i.amount), 0), COUNT(i) " +
           "FROM IncomeEntity i WHERE i.user.id = :userId GROUP BY i.category.id, i.category.name, i.category.icon ORDER BY SUM(i.amount) DESC")
    List<Object[]> sumByCategoryForUser(@Param("userId") Long userId);
}
