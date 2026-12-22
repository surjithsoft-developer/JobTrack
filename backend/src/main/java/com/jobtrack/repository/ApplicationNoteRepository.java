
package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.ApplicationNote;

@Repository
public interface ApplicationNoteRepository
        extends JpaRepository<ApplicationNote, Long> {

    // Get all notes for a job application
    List<ApplicationNote> findByApplicationId(Long applicationId);

    // Get notes belonging to a particular user
    List<ApplicationNote> findByApplicationUserId(Long userId);
}
