
package com.jobtrack.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.jobtrack.entity.ActivityLog;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class ActivityLogRepositoryTest {

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    // Test 1: Find all activities belonging to a user
    @Test
    void findByUserIdOrderByCreatedAtDesc_ShouldReturnUserActivities() {

        User user = RepositoryTestData.createUser(
                userRepository, "activity1@example.com");

        User anotherUser = RepositoryTestData.createUser(
                userRepository, "activity2@example.com");

        createActivity(user, null, "APPLICATION_CREATED",
                "Created application");

        createActivity(anotherUser, null, "APPLICATION_UPDATED",
                "Updated application");

        List<ActivityLog> activities =
                activityLogRepository.findByUserIdOrderByCreatedAtDesc(
                        user.getId());

        assertThat(activities).hasSize(1);
        assertThat(activities.get(0).getUser().getId())
                .isEqualTo(user.getId());
        assertThat(activities.get(0).getAction())
                .isEqualTo("APPLICATION_CREATED");
    }

    // Test 2: Verify activities are returned newest first
    @Test
    void findByUserIdOrderByCreatedAtDesc_ShouldReturnNewestFirst() {

        User user = RepositoryTestData.createUser(
                userRepository, "activity3@example.com");

        ActivityLog olderActivity = createActivity(
                user, null, "APPLICATION_CREATED", "Older activity");

        ActivityLog newerActivity = createActivity(
                user, null, "APPLICATION_UPDATED", "Newer activity");

        // Set deterministic timestamps for ordering verification.
        jdbcTemplate.update(
                "UPDATE activity_logs SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.of(2026, 1, 1, 10, 0)),
                olderActivity.getId());

        jdbcTemplate.update(
                "UPDATE activity_logs SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.of(2026, 1, 2, 10, 0)),
                newerActivity.getId());

        // Clear cached entities so the query reads updated timestamps.
        entityManager.clear();

        List<ActivityLog> activities =
                activityLogRepository.findByUserIdOrderByCreatedAtDesc(
                        user.getId());

        assertThat(activities).hasSize(2);
        assertThat(activities)
                .extracting(ActivityLog::getAction)
                .containsExactly(
                        "APPLICATION_UPDATED",
                        "APPLICATION_CREATED");
    }

    // Test 3: Find activities belonging to a specific application
    @Test
    void findByUserIdAndApplication_IdOrderByCreatedAtDesc_ShouldReturnApplicationActivities() {

        User user = RepositoryTestData.createUser(
                userRepository, "activity4@example.com");

        JobApplication application1 =
                RepositoryTestData.createApplication(
                        jobApplicationRepository,
                        user,
                        null,
                        "Java Developer",
                        "APPLIED");

        JobApplication application2 =
                RepositoryTestData.createApplication(
                        jobApplicationRepository,
                        user,
                        null,
                        "Backend Developer",
                        "APPLIED");

        createActivity(user, application1,
                "APPLICATION_CREATED", "Created Java application");

        createActivity(user, application1,
                "APPLICATION_STATUS_CHANGED", "Updated Java application");

        createActivity(user, application2,
                "APPLICATION_CREATED", "Created backend application");

        List<ActivityLog> activities =
                activityLogRepository
                        .findByUserIdAndApplication_IdOrderByCreatedAtDesc(
                                user.getId(),
                                application1.getId());

        assertThat(activities).hasSize(2);

        assertThat(activities)
                .allSatisfy(activity ->
                        assertThat(activity.getApplication().getId())
                                .isEqualTo(application1.getId()));
    }

    // Test 4: Do not return another user's application activities
    @Test
    void findByUserIdAndApplication_IdOrderByCreatedAtDesc_ShouldNotReturnAnotherUsersActivities() {

        User user1 = RepositoryTestData.createUser(
                userRepository, "activity5@example.com");

        User user2 = RepositoryTestData.createUser(
                userRepository, "activity6@example.com");

        JobApplication application =
                RepositoryTestData.createApplication(
                        jobApplicationRepository,
                        user2,
                        null,
                        "Java Developer",
                        "APPLIED");

        createActivity(user2, application,
                "APPLICATION_CREATED", "User 2 activity");

        List<ActivityLog> activities =
                activityLogRepository
                        .findByUserIdAndApplication_IdOrderByCreatedAtDesc(
                                user1.getId(),
                                application.getId());

        assertThat(activities).isEmpty();
    }

    // Test 5: Find activities by action
    @Test
    void findByAction_ShouldReturnMatchingActivities() {

        User user = RepositoryTestData.createUser(
                userRepository, "activity7@example.com");

        createActivity(user, null,
                "APPLICATION_CREATED", "First application");

        createActivity(user, null,
                "APPLICATION_CREATED", "Second application");

        createActivity(user, null,
                "APPLICATION_UPDATED", "Updated application");

        List<ActivityLog> activities =
                activityLogRepository.findByAction("APPLICATION_CREATED");

        assertThat(activities).hasSize(2);

        assertThat(activities)
                .allSatisfy(activity ->
                        assertThat(activity.getAction())
                                .isEqualTo("APPLICATION_CREATED"));
    }

    // Test 6: Return empty list when no matching action exists
    @Test
    void findByAction_ShouldReturnEmptyListWhenActionDoesNotExist() {

        List<ActivityLog> activities =
                activityLogRepository.findByAction("UNKNOWN_ACTION");

        assertThat(activities).isEmpty();
    }

    // Test helper
    private ActivityLog createActivity(
            User user,
            JobApplication application,
            String action,
            String description) {

        ActivityLog activity = new ActivityLog();

        activity.setUser(user);
        activity.setApplication(application);
        activity.setAction(action);
        activity.setDescription(description);

        if (application != null) {
            activity.setEntityType("APPLICATION");
            activity.setEntityId(application.getId());
        }

        return activityLogRepository.saveAndFlush(activity);
    }
}
