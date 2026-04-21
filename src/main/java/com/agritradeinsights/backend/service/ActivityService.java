// service/ActivityService.java (Interface)
package com.agritradeinsights.backend.service;
import com.agritradeinsights.backend.dto.AdminActivityDto;
import com.agritradeinsights.backend.repository.ContentInsightRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.repository.UserRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public interface ActivityService {
    List<AdminActivityDto> getRecentAdminActivities(int limit);
}
