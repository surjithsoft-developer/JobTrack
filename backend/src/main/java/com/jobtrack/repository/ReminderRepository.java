
package com.jobtrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jobtrack.entity.Reminder;

@Repository
public interface ReminderRepository extends JpaRepository<Reminder, Long> {

	// Get all reminders for an application
	List<Reminder> findByApplicationId(Long applicationId);

	// Get pending reminders
	List<Reminder> findByCompletedFalse();

	// Get completed reminders
	List<Reminder> findByCompletedTrue();

	long countByApplication_User_IdAndApplication_DeletedAtIsNullAndCompletedFalse(Long userId);
}
