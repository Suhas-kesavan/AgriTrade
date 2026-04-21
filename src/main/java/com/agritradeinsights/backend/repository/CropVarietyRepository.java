package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.Crop;
import com.agritradeinsights.backend.entity.CropVariety;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CropVarietyRepository extends JpaRepository<CropVariety, Long> {


    List<CropVariety> findByCropId(Long cropId);
    boolean existsByCropId(Long cropId);

    Optional<CropVariety> findByCropAndNameIgnoreCase(Crop crop, String genericVarietyName);
}
