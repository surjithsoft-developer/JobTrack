
package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.Document;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    // Get all documents belonging to a user
    List<Document> findByUserId(Long userId);

    // Get documents attached to a job application
    List<Document> findByApplicationIdAndUserId(
            Long applicationId, Long userId);
}
