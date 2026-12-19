package com.agrisync.repository;

import com.agrisync.entity.CategoryActivityMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryActivityMappingRepository extends JpaRepository<CategoryActivityMapping, Long> {
    List<CategoryActivityMapping> findByActivityId(Long activityId);
    List<CategoryActivityMapping> findByCategoryId(Long categoryId);
    Optional<CategoryActivityMapping> findByCategoryIdAndActivityId(Long categoryId, Long activityId);
}
