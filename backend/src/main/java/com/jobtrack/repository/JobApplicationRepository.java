package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.JobApplication;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByUserIdAndDeletedAtIsNull(Long userId);

    List<JobApplication> findByUserIdAndStatusAndDeletedAtIsNull(Long userId, String status);

    List<JobApplication> findByUserIdAndCompany_IdAndDeletedAtIsNull(
            Long userId, Long companyId);

    long countByUserIdAndDeletedAtIsNull(Long userId);

    long countByUserIdAndStatusAndDeletedAtIsNull(Long userId, String status);
}