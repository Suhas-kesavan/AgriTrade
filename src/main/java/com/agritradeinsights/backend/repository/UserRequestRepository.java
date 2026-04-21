package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.UserRequest;
import com.agritradeinsights.backend.entity.enums.RequestStatus; // Import enum
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List; // Import List
import java.util.Optional;

@Repository
public interface UserRequestRepository extends JpaRepository<UserRequest, Long>, JpaSpecificationExecutor<UserRequest> {

    // --- Existing Methods ---
    Page<UserRequest> findByUserId(Long userId, Pageable pageable);
    Optional<UserRequest> findByIdAndUserId(Long id, Long userId);

    // --- NEW Method for Dashboard ---

    /**
     * Counts requests for a user that match one of the specified statuses.
     * @param userId The ID of the user.
     * @param statuses A List of RequestStatus enums (e.g., PENDING, IN_PROGRESS).
     * @return The count of matching requests.
     */
    long countByUserIdAndStatusIn(Long userId, List<RequestStatus> statuses);

    long countByStatusAndUserRegion(RequestStatus requestStatus, String region);

    // repository/UserRequestRepository.java
    long countByStatus(RequestStatus status); // Add this method
}
