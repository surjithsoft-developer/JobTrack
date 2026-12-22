
package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.ApplicationStatusHistory;

@Repository
public interface ApplicationStatusHistoryRepository
        extends JpaRepository<ApplicationStatusHistory, Long> {

    // Get complete status history for an application
    List<ApplicationStatusHistory> findByApplicationIdOrderByChangedAtDesc(
            Long applicationId);

    // Get status changes made by a particular user
    List<ApplicationStatusHistory> findByChangedByUserId(Long userId);
}
