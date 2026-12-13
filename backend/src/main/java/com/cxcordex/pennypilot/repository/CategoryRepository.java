package com.cxcordex.pennypilot.repository;

import com.cxcordex.pennypilot.entity.CategoryEntity;
import com.cxcordex.pennypilot.enums.CategoryType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    List<CategoryEntity> findAllByUserIdOrderByTypeAscNameAsc(Long userId);

    List<CategoryEntity> findAllByUserIdAndTypeOrderByNameAsc(Long userId, CategoryType type);

    Optional<CategoryEntity> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndNameIgnoreCaseAndType(Long userId, String name, CategoryType type);

    boolean existsByUserIdAndNameIgnoreCaseAndTypeAndIdNot(Long userId, String name, CategoryType type, Long id);
}
