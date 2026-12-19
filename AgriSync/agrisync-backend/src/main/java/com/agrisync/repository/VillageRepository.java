package com.agrisync.repository;

import com.agrisync.entity.Village;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VillageRepository extends JpaRepository<Village, Long> {
    List<Village> findByMandalIdAndActiveTrueOrderByNameAsc(Long mandalId);
    Optional<Village> findByMandalIdAndNameIgnoreCase(Long mandalId, String name);
}
