// service/ActivityServiceImpl.java (Implementation)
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
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

// ... imports for entities, repos, DTO, Instant, PageRequest, Sort, Collectors etc. ...
@Service
@Transactional(readOnly = true)
public class ActivityServiceImpl implements ActivityService {
    @Autowired
    private UserRepository userRepository;
    @Autowired private UserRequestRepository userRequestRepository;
    @Autowired private ContentInsightRepository contentInsightRepository;
    // Inject other repos if needed

    @Override
    public List<AdminActivityDto> getRecentAdminActivities(int limit) {
        List<AdminActivityDto> activities = new ArrayList<>();
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")); // Sort by creation time generally

        // Fetch recent User Registrations (using createdAt)
        userRepository.findAll(pageable).getContent().forEach(user ->
            activities.add(new AdminActivityDto(
                user.getCreatedAt(), "NEW_USER",
                "User registered: " + user.getEmail(),
                user.getId(), null // Actor is the user themselves
            ))
        );

        // Fetch recent User Requests (using submittedDate)
        Pageable requestPageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "submittedDate"));
        userRequestRepository.findAll(requestPageable).getContent().forEach(req ->
             activities.add(new AdminActivityDto(
                req.getSubmittedDate(), "NEW_REQUEST",
                "Request #" + req.getId() + " (" + req.getRequestType() + ") submitted",
                req.getId(), req.getUser().getId()
             ))
        );

        // Fetch recent Content Creation (using createdAt)
        contentInsightRepository.findAll(pageable).getContent().forEach(content ->
             activities.add(new AdminActivityDto(
                content.getCreatedAt(), "NEW_CONTENT",
                "Content created: '" + content.getTitle() + "' (" + content.getStatus() + ")",
                content.getId(), content.getAuthor().getId()
             ))
        );

        // Add other activities (e.g., recent logins, failed logins - requires audit log)

        // Sort combined list by timestamp descending and take limit
        activities.sort(Comparator.comparing(AdminActivityDto::getTimestamp).reversed());
        return activities.stream().limit(limit).collect(Collectors.toList());
    }
}
