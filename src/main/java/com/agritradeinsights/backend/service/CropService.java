package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.CropVarietyInfo;
import com.agritradeinsights.backend.dto.crops.CropCreateRequest;
import com.agritradeinsights.backend.dto.crops.CropDto;
import com.agritradeinsights.backend.dto.crops.CropVarietyDto;
import com.agritradeinsights.backend.entity.Crop;
import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.CropMapper;
import com.agritradeinsights.backend.mapper.CropVarietyMapper;
import com.agritradeinsights.backend.repository.CropRepository;
import com.agritradeinsights.backend.repository.CropVarietyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface CropService {
    List<CropDto> getAllCrops();

    CropDto getCropById(Long id);

    CropDto createCrop(CropCreateRequest cropRequest);

    // Add update/delete methods if needed
    List<CropVarietyDto> getVarietiesForCrop(Long cropId);
    // Add methods for creating/managing varieties
    List<CropVarietyDto> getAllVarietiesList(); // <<< NEW METHOD SIGNATURE

    List<CropVarietyInfo> getLocalVarietiesForUser(Long userId); // <<< NEW METHOD


    Page<CropVarietyInfo> getLocalVarietiesForUser(Long userId, Pageable pageable); // <<< UPDATED SIGNATURE

    CropVarietyDto createCropVariety(CropVarietyDto cropVarietyDto);
    CropVarietyDto updateCropVariety(Long id, CropVarietyDto cropVarietyDto);
    void deleteCropVariety(Long id);
    CropVarietyDto getCropVarietyById(Long id);

}

@Service
@Transactional
class CropServiceImpl implements CropService {

    @Autowired
    private CropRepository cropRepository;
    @Autowired
    private CropVarietyRepository varietyRepository;
    @Autowired
    private CropMapper cropMapper; // Inject CropMapper
    @Autowired
    private CropVarietyMapper varietyMapper; // Inject CropVarietyMapper
    @Autowired
    private CropVarietyRepository cropVarietyRepository; // Inject

    private static final Logger log = LoggerFactory.getLogger(CropServiceImpl.class);

    @Override
    public List<CropDto> getAllCrops() {
        List<Crop> crops = cropRepository.findAll();
        // Use mapper for the list
        return cropMapper.toDtoList(crops);
    }

    @Override
    public CropDto getCropById(Long id) {
        Crop crop = cropRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Crop", "id", id));
        // Use mapper for single object
        return cropMapper.toDto(crop);
    }

    @Override
    public CropDto createCrop(CropCreateRequest cropRequest) {
        // Use mapper to convert request DTO to entity
        Crop crop = cropMapper.toEntity(cropRequest);
        // Note: The mapper ignored the 'varieties' list, which is correct for creation.
        Crop savedCrop = cropRepository.save(crop);
        // Use mapper to convert saved entity back to response DTO
        return cropMapper.toDto(savedCrop);
    }

    @Override
    public List<CropVarietyDto> getVarietiesForCrop(Long cropId) {
        Crop crop = cropRepository.findById(cropId) // Fetch Crop to ensure it exists
                .orElseThrow(() -> new ResourceNotFoundException("Crop", "id", cropId));
        // Fetch varieties separately if lazy loading or just use crop.getVarieties() if eager/fetched
        List<CropVariety> varieties = varietyRepository.findByCropId(cropId); // Or use crop.getVarieties() directly if appropriate
        // Use variety mapper
        return varietyMapper.toDtoList(varieties);
    }

    public void deleteCrop(Long id) {
        log.warn("Deleting crop with ID: {}", id);
        Crop crop = cropRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Crop", "id", id));

        // --- NEW Dependency Check ---
        boolean hasVarieties = cropVarietyRepository.existsByCropId(id);
        if (hasVarieties) {
            log.error("Attempted to delete Crop ID {} which still has associated CropVarieties.", id);
            throw new DataIntegrityViolationException("Cannot delete Crop ID " + id + " as it has associated varieties. Delete varieties first.");
        }
        // --- End Check ---

        cropRepository.delete(crop);
        log.info("Crop deleted successfully for ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CropVarietyDto> getAllVarietiesList() {
        log.debug("Fetching list of all crop varieties");
        // Fetch all varieties, sort by name for consistent ordering
        List<CropVariety> varieties = varietyRepository.findAll(Sort.by("name"));
        // Use existing mapper
        return varietyMapper.toDtoList(varieties);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CropVarietyInfo> getLocalVarietiesForUser(Long userId) {
        // For now, return all varieties sorted by name.
        // TODO: Future enhancement: Filter varieties based on user's region or common crops in their market alerts/data.
        log.debug("Fetching all varieties list for user ID {} (no regional filtering currently)", userId);
        List<CropVariety> varieties = varietyRepository.findAll(Sort.by("name"));
        return varietyMapper.toCropVarietyInfoList(varieties);
    }


    @Override
    @Transactional(readOnly = true)
    public Page<CropVarietyInfo> getLocalVarietiesForUser(Long userId, Pageable pageable) { // <<< UPDATED SIGNATURE
        // For now, return all varieties paginated, sorted by name.
        // TODO: Future enhancement: Filter based on user context.
        log.debug("Fetching paginated varieties list for user ID {} (no regional filtering currently), pageable: {}", userId, pageable);
        // Use findAll(Pageable) which is inherited from JpaRepository
        Page<CropVariety> varietyPage = varietyRepository.findAll(pageable); // <<< USE PAGINATED METHOD
        // Map the Page content to DTOs
        return varietyPage.map(varietyMapper::toCropVarietyInfo); // <<< USE Page.map
    }

    @Override
    @Transactional(readOnly = true)
    public CropVarietyDto createCropVariety(CropVarietyDto cropVarietyDto) {
        CropVariety cropVariety = varietyMapper.toEntity(cropVarietyDto);
        CropVariety savedCropVariety = varietyRepository.save(cropVariety);
        return varietyMapper.toDto(savedCropVariety);
    }

    @Override
    public CropVarietyDto updateCropVariety(Long id, CropVarietyDto cropVarietyDto) {
        CropVariety existingCropVariety = varietyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crop Variety", "id", id));
        // Update fields as necessary
        existingCropVariety.setName(cropVarietyDto.getName());
        existingCropVariety.setDescription(cropVarietyDto.getDescription());
        // Save and return updated entity
        CropVariety updatedCropVariety = varietyRepository.save(existingCropVariety);
        return varietyMapper.toDto(updatedCropVariety);
    }

    @Override
    public void deleteCropVariety(Long id) {
        CropVariety cropVariety = varietyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crop Variety", "id", id));
        varietyRepository.delete(cropVariety);
    }

    @Override
    public CropVarietyDto getCropVarietyById(Long id) {
        CropVariety cropVariety = varietyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crop Variety", "id", id));
        return varietyMapper.toDto(cropVariety);
    }

}
