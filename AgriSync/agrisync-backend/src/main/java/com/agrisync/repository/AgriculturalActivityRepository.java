package com.agrisync.repository;

import com.agrisync.entity.AgriculturalActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgriculturalActivityRepository extends JpaRepository<AgriculturalActivity, Long> {
    List<AgriculturalActivity> findByActiveTrueOrderByNameAsc();
    Optional<AgriculturalActivity> findBySlugIgnoreCase(String slug);
}
