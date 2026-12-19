package com.agrisync.repository;

import com.agrisync.entity.District;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DistrictRepository extends JpaRepository<District, Long> {
    List<District> findByActiveTrueOrderByNameAsc();
    Optional<District> findByNameIgnoreCase(String name);
    Optional<District> findByCodeIgnoreCase(String code);
}
