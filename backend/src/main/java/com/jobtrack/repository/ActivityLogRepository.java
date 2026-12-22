
package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.ActivityLog;

@Repository
public interface ActivityLogRepository
        extends JpaRepository<ActivityLog, Long> {

    // Get all activities of a user, newest first
    List<ActivityLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Get activities for a specific application
    List<ActivityLog> findByUserIdAndApplication_IdOrderByCreatedAtDesc(
            Long userId,
            Long applicationId
    );

    // Find activities by action
    List<ActivityLog> findByAction(String action);
}
