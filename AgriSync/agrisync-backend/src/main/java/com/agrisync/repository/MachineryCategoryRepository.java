package com.agrisync.repository;

import com.agrisync.entity.MachineryCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MachineryCategoryRepository extends JpaRepository<MachineryCategory, Long> {
    List<MachineryCategory> findByActiveTrueOrderByNameAsc();
    Optional<MachineryCategory> findBySlugIgnoreCase(String slug);
    Optional<MachineryCategory> findByNameIgnoreCase(String name);
}
