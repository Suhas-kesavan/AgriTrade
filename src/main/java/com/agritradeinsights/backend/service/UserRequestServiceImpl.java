package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.*;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.UserRequest;
import com.agritradeinsights.backend.entity.enums.RequestStatus; // Import status enum
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.UserRequestMapper;
import com.agritradeinsights.backend.repository.UserRequestRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UserRequestServiceImpl implements UserRequestService {

    private static final Logger log = LoggerFactory.getLogger(UserRequestServiceImpl.class);

    @Autowired private UserRequestRepository requestRepository;
    @Autowired private UserRequestMapper requestMapper;
    @Autowired private UserRepository userRepository; // Needed for getting User reference

    @Override
    public UserRequestDto createRequest(UserRequestCreateDto createDto) {
        Long currentUserId = getCurrentUserId();
        log.info("User ID {} creating request of type {}", currentUserId, createDto.getRequestType());

        User currentUser = userRepository.getReferenceById(currentUserId); // Get user reference

        UserRequest request = requestMapper.createDtoToEntity(createDto);
        request.setUser(currentUser);
        request.setStatus(RequestStatus.PENDING); // Set initial status
        // submittedDate is set automatically by @CreationTimestamp

        UserRequest savedRequest = requestRepository.save(request);
        log.info("Request created successfully with ID {} for user ID {}", savedRequest.getId(), currentUserId);
        return requestMapper.toDto(savedRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserRequestDto> findRequestsForCurrentUser(Pageable pageable) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching requests for user ID {}, pageable: {}", currentUserId, pageable);
        Page<UserRequest> requestPage = requestRepository.findByUserId(currentUserId, pageable);
        return requestPage.map(requestMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserRequestDto> findRequestByIdForCurrentUser(Long id) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching request ID {} for user ID {}", id, currentUserId);
        return requestRepository.findByIdAndUserId(id, currentUserId)
                                .map(requestMapper::toDto);
    }


    @Override
    @Transactional(readOnly = true)
    public Page<AdminUserRequestDto> findAllRequestsAdmin(UserRequestFilterDto filter, Pageable pageable) {
        log.debug("Admin fetching filtered user requests: filters={}, pageable={}", filter, pageable);

        Specification<UserRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Join with User entity remains the same
            Join<UserRequest, User> userJoin = root.join("user", JoinType.LEFT);

            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }
            if (filter.getRequestType() != null) {
                predicates.add(cb.equal(root.get("requestType"), filter.getRequestType()));
            }
            if (filter.getUserId() != null) {
                predicates.add(cb.equal(userJoin.get("id"), filter.getUserId()));
            }
            if (StringUtils.hasText(filter.getUserEmail())) {
                predicates.add(cb.equal(cb.lower(userJoin.get("email")), filter.getUserEmail().toLowerCase()));
            }
            // --- NEW PREDICATE for userRegion ---
            if (StringUtils.hasText(filter.getUserRegion())) {
                // Assuming region is stored as case-insensitive or we match case-insensitively
                predicates.add(cb.equal(cb.lower(userJoin.get("region")), filter.getUserRegion().toLowerCase()));
            }
            // --- END NEW PREDICATE ---
            if (filter.getSubmittedAfter() != null) {
                Instant startInstant = filter.getSubmittedAfter().atStartOfDay().toInstant(ZoneOffset.UTC);
                predicates.add(cb.greaterThanOrEqualTo(root.get("submittedDate"), startInstant));
            }
            if (filter.getSubmittedBefore() != null) {
                Instant endInstant = filter.getSubmittedBefore().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
                predicates.add(cb.lessThan(root.get("submittedDate"), endInstant));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<UserRequest> requestPage = requestRepository.findAll(spec, pageable);
        return requestPage.map(requestMapper::toAdminDto);
    }






    @Override
    @Transactional(readOnly = true)
    public Optional<AdminUserRequestDto> findRequestByIdAdmin(Long id) {
        log.debug("Admin fetching user request by ID: {}", id);
        return requestRepository.findById(id)
                .map(requestMapper::toAdminDto); // Use admin DTO mapping
    }

    @Override
    public AdminUserRequestDto updateRequestAdmin(Long id, AdminUserRequestUpdateDto updateDto) {
        log.info("Admin updating user request ID: {}", id);
        UserRequest existingRequest = requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserRequest", "id", id));

        // Use mapper to update allowed fields (status, priority, adminNotes)
        requestMapper.updateEntityFromAdminDto(updateDto, existingRequest);

        // TODO: Add logic here if changing status should trigger notifications (e.g., email user)
        // if (status changed...) { emailService.send(...) }

        UserRequest updatedRequest = requestRepository.save(existingRequest);
        log.info("User request ID {} updated successfully by admin to status {}", updatedRequest.getId(), updatedRequest.getStatus());
        return requestMapper.toAdminDto(updatedRequest); // Return admin DTO
    }



    // Helper to get current user ID (same as used in AlertConfigurationServiceImpl)
    private Long getCurrentUserId() {
         Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
         if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
             throw new IllegalStateException("Cannot determine current authenticated user.");
         }
         Object principal = authentication.getPrincipal();
         if (principal instanceof UserDetailsImpl) {
             return ((UserDetailsImpl) principal).getId();
         } else {
             log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
             throw new IllegalStateException("Unexpected principal type in security context.");
         }
    }
}
