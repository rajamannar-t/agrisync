package com.agrisync.controller;

import com.agrisync.dto.Dto.*;
import com.agrisync.repository.AgriculturalActivityRepository;
import com.agrisync.repository.CategoryActivityMappingRepository;
import com.agrisync.repository.MachineryCategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReferenceController {
    private final MachineryCategoryRepository categoryRepository;
    private final AgriculturalActivityRepository activityRepository;
    private final CategoryActivityMappingRepository mappingRepository;

    public ReferenceController(MachineryCategoryRepository categoryRepository,
                               AgriculturalActivityRepository activityRepository,
                               CategoryActivityMappingRepository mappingRepository) {
        this.categoryRepository = categoryRepository;
        this.activityRepository = activityRepository;
        this.mappingRepository = mappingRepository;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDto>> getCategories() {
        List<CategoryDto> list = categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDefaultHoursPerAcre(), c.isActive()))
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/activities")
    public ResponseEntity<List<ActivityDto>> getActivities() {
        List<ActivityDto> list = activityRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(a -> {
                    List<CategorySuitabilityDto> cats = mappingRepository.findByActivityId(a.getId()).stream()
                            .map(m -> new CategorySuitabilityDto(m.getCategory().getId(), m.getCategory().getName(), m.getSuitabilityScore(), m.isPrimary()))
                            .toList();
                    return new ActivityDto(a.getId(), a.getName(), a.getSlug(), a.getDescription(), a.isActive(), cats);
                })
                .toList();
        return ResponseEntity.ok(list);
    }
}
