package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.FarmerDashboardDto;
import com.agritradeinsights.backend.dto.LocalPriceDto;
import com.agritradeinsights.backend.dto.OfficerDashboardDto;
import com.agritradeinsights.backend.dto.TraderDashboardDto;

import java.util.List;
// Import other dashboard DTOs later (OfficerDashboardDto, TraderDashboardDto)

/**
 * Service interface for retrieving data tailored for specific user role dashboards.
 */
public interface DashboardService {

    /**
     * Gathers and aggregates data needed for the Farmer dashboard.
     * @param userId The ID of the currently authenticated farmer user.
     * @return FarmerDashboardDto containing relevant data.
     */
    FarmerDashboardDto getFarmerDashboardData(Long userId);

    // Add methods for other roles later:
    // TraderDashboardDto getTraderDashboardData(Long userId);
    OfficerDashboardDto getOfficerDashboardData(Long userId); // Add this method

    TraderDashboardDto getTraderDashboardData(Long userId); // Add this method

    List<LocalPriceDto> getFarmerLocalPrices(Long userId, int limit); // <<< NEW METHOD

}
