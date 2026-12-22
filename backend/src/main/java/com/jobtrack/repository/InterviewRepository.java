package com.jobtrack.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.Interview;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {

    // Get interviews for a specific application owned by the user.
    // Excludes interviews linked to soft-deleted applications.
    List<Interview> findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(
            Long applicationId,
            Long userId
    );

    // Get interviews by user and status.
    // Excludes interviews linked to soft-deleted applications.
    List<Interview> findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
            Long userId,
            String status
    );

    // Count upcoming scheduled interviews for the dashboard.
    @Query("""
            SELECT COUNT(i)
            FROM Interview i
            WHERE i.application.user.id = :userId
              AND i.application.deletedAt IS NULL
              AND i.scheduledAt > :dateTime
              AND i.status = :status
            """)
    long countByApplication_User_IdAndApplication_DeletedAtIsNullAndScheduledAtAfterAndStatus(
            @Param("userId") Long userId,
            @Param("dateTime") LocalDateTime dateTime,
            @Param("status") String status
    );
}