package com.agrisync.service;

import com.agrisync.dto.Dto.*;
import com.agrisync.entity.District;
import com.agrisync.entity.Mandal;
import com.agrisync.entity.Village;
import com.agrisync.exception.BadRequestException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.DistrictRepository;
import com.agrisync.repository.MandalRepository;
import com.agrisync.repository.VillageRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
public class LocationService {
    private final DistrictRepository districtRepository;
    private final MandalRepository mandalRepository;
    private final VillageRepository villageRepository;

    public LocationService(DistrictRepository districtRepository, MandalRepository mandalRepository, VillageRepository villageRepository) {
        this.districtRepository = districtRepository;
        this.mandalRepository = mandalRepository;
        this.villageRepository = villageRepository;
    }

    @Cacheable("districts")
    @Transactional(readOnly = true)
    public List<DistrictDto> getDistricts() {
        return districtRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(d -> new DistrictDto(d.getId(), d.getStateName(), d.getName(), d.getCode(), d.getLatitude(), d.getLongitude()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MandalDto> getMandals(Long districtId) {
        if (!districtRepository.existsById(districtId)) {
            throw new ResourceNotFoundException("District not found.");
        }
        return mandalRepository.findByDistrictIdAndActiveTrueOrderByNameAsc(districtId).stream()
                .map(m -> new MandalDto(m.getId(), m.getDistrict().getId(), m.getName(), m.getCode(), m.getLatitude(), m.getLongitude()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VillageDto> getVillages(Long mandalId) {
        if (!mandalRepository.existsById(mandalId)) {
            throw new ResourceNotFoundException("Mandal not found.");
        }
        return villageRepository.findByMandalIdAndActiveTrueOrderByNameAsc(mandalId).stream()
                .map(v -> new VillageDto(v.getId(), v.getMandal().getId(), v.getName(), v.getPincode(), v.getLatitude(), v.getLongitude()))
                .toList();
    }

    /**
     * Imports official Andhra Pradesh location rows from CSV with columns:
     * district_name,district_code,mandal_name,village_name,pincode,latitude,longitude
     * Coordinates are optional and never fabricated.
     */
    @CacheEvict(value = "districts", allEntries = true)
    @Transactional
    public Map<String, Integer> importCsvDataset(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Upload a non-empty CSV file.");
        }
        int districtsAdded = 0, mandalsAdded = 0, villagesAdded = 0;
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreSurroundingSpaces(true).build();
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            for (CSVRecord rec : parser) {
                String dName = rec.get("district_name").trim();
                String dCode = rec.isMapped("district_code") ? rec.get("district_code").trim() : dName.toUpperCase().replaceAll("[^A-Z0-9]", "_");
                String mName = rec.get("mandal_name").trim();
                String vName = rec.get("village_name").trim();
                String pincode = rec.isMapped("pincode") ? rec.get("pincode").trim() : null;
                BigDecimal lat = parseNullableDecimal(rec.isMapped("latitude") ? rec.get("latitude") : null);
                BigDecimal lng = parseNullableDecimal(rec.isMapped("longitude") ? rec.get("longitude") : null);

                District district = districtRepository.findByNameIgnoreCase(dName).orElse(null);
                if (district == null) {
                    district = new District();
                    district.setStateName("Andhra Pradesh");
                    district.setName(dName);
                    district.setCode(dCode.length() > 16 ? dCode.substring(0, 16) : dCode);
                    district.setLatitude(lat);
                    district.setLongitude(lng);
                    district = districtRepository.save(district);
                    districtsAdded++;
                }

                Mandal mandal = mandalRepository.findByDistrictIdAndNameIgnoreCase(district.getId(), mName).orElse(null);
                if (mandal == null) {
                    mandal = new Mandal();
                    mandal.setDistrict(district);
                    mandal.setName(mName);
                    mandal.setLatitude(lat);
                    mandal.setLongitude(lng);
                    mandal = mandalRepository.save(mandal);
                    mandalsAdded++;
                }

                if (villageRepository.findByMandalIdAndNameIgnoreCase(mandal.getId(), vName).isEmpty()) {
                    Village village = new Village();
                    village.setMandal(mandal);
                    village.setName(vName);
                    village.setPincode(pincode);
                    village.setLatitude(lat);
                    village.setLongitude(lng);
                    villageRepository.save(village);
                    villagesAdded++;
                }
            }
        } catch (Exception ex) {
            throw new BadRequestException("Could not parse location CSV dataset: " + ex.getMessage());
        }
        return Map.of("districtsAdded", districtsAdded, "mandalsAdded", mandalsAdded, "villagesAdded", villagesAdded);
    }

    private BigDecimal parseNullableDecimal(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return new BigDecimal(raw.trim());
    }
}
