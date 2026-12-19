package com.agrisync.repository;

import com.agrisync.entity.Mandal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MandalRepository extends JpaRepository<Mandal, Long> {
    List<Mandal> findByDistrictIdAndActiveTrueOrderByNameAsc(Long districtId);
    Optional<Mandal> findByDistrictIdAndNameIgnoreCase(Long districtId, String name);
}
