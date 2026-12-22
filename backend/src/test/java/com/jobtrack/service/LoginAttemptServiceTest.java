
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentMap;
import java.time.LocalDateTime;
class LoginAttemptServiceTest {

    private LoginAttemptService loginAttemptService;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService();
    }

    @Test
    void isLocked_ShouldReturnFalse_WhenNoFailedAttemptsExist() {
        // Arrange
        String key = "test@example.com_127.0.0.1";

        // Act
        boolean result = loginAttemptService.isLocked(key);

        // Assert
        assertFalse(result);
    }

    @Test
    void recordFailedAttempt_ShouldNotLock_WhenFirstAttemptOccurs() {
        // Arrange
        String key = "test@example.com_127.0.0.1";

        // Act
        loginAttemptService.recordFailedAttempt(key);

        // Assert
        assertFalse(loginAttemptService.isLocked(key));
    }

    @Test
    void recordFailedAttempt_ShouldLock_WhenFiveFailedAttemptsOccur() {
        // Arrange
        String key = "test@example.com_127.0.0.1";

        // Act
        for (int i = 0; i < 5; i++) {
            loginAttemptService.recordFailedAttempt(key);
        }

        // Assert
        assertTrue(loginAttemptService.isLocked(key));
    }
    
    @Test
    void resetAttempts_ShouldRemoveFailedAttemptHistory() {
        // Arrange
        String key = "test@example.com_127.0.0.1";

        loginAttemptService.recordFailedAttempt(key);
        loginAttemptService.recordFailedAttempt(key);

        // Act
        loginAttemptService.resetAttempts(key);

        // Assert
        assertFalse(loginAttemptService.isLocked(key));

        // Verify a fresh attempt starts from one
        loginAttemptService.recordFailedAttempt(key);

        assertFalse(loginAttemptService.isLocked(key));
    }
    
    @Test
    void recordFailedAttempt_ShouldTrackEachKeyIndependently() {
        // Arrange
        String userA = "userA@example.com_127.0.0.1";
        String userB = "userB@example.com_127.0.0.1";

        // Act
        for (int i = 0; i < 5; i++) {
            loginAttemptService.recordFailedAttempt(userA);
        }

        loginAttemptService.recordFailedAttempt(userB);

        // Assert
        assertTrue(loginAttemptService.isLocked(userA));
        assertFalse(loginAttemptService.isLocked(userB));
    }
    
    @Test
    void isLocked_ShouldReturnFalse_WhenLockoutPeriodExpires()
            throws Exception {

        // Arrange
        String key = "test@example.com_127.0.0.1";

        for (int i = 0; i < 5; i++) {
            loginAttemptService.recordFailedAttempt(key);
        }

        // Access private loginAttempts map using reflection
        Field field = LoginAttemptService.class.getDeclaredField("loginAttempts");
        field.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, LoginAttempt> attempts =
                (ConcurrentMap<String, LoginAttempt>) field.get(loginAttemptService);

        // Simulate expired lockout
        attempts.get(key).setLockedUntil(
                LocalDateTime.now().minusMinutes(1)
        );

        // Act
        boolean result = loginAttemptService.isLocked(key);

        // Assert
        assertFalse(result);
    }
    
    @Test
    void recordFailedAttempt_ShouldResetCounter_WhenInactiveForMoreThan15Minutes()
            throws Exception {

        // Arrange
        String key = "test@example.com_127.0.0.1";

        loginAttemptService.recordFailedAttempt(key);
        loginAttemptService.recordFailedAttempt(key);

        Field field = LoginAttemptService.class.getDeclaredField("loginAttempts");
        field.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, LoginAttempt> attempts =
                (ConcurrentMap<String, LoginAttempt>) field.get(loginAttemptService);

        attempts.get(key).setLastAttemptTime(
                LocalDateTime.now().minusMinutes(16)
        );

        // Act
        loginAttemptService.recordFailedAttempt(key);

        // Assert
        assertEquals(1, attempts.get(key).getAttempts());
    }
    
    @Test
    void cleanupExpiredLockouts_ShouldRemoveExpiredLockoutRecords()
            throws Exception {

        // Arrange
        String key = "test@example.com_127.0.0.1";

        for (int i = 0; i < 5; i++) {
            loginAttemptService.recordFailedAttempt(key);
        }

        Field field = LoginAttemptService.class.getDeclaredField("loginAttempts");
        field.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, LoginAttempt> attempts =
                (ConcurrentMap<String, LoginAttempt>) field.get(loginAttemptService);

        attempts.get(key).setLockedUntil(
                LocalDateTime.now().minusMinutes(1)
        );

        // Act
        loginAttemptService.cleanupExpiredLockouts();

        // Assert
        assertFalse(attempts.containsKey(key));
    }
    
    @Test
    void cleanupExpiredLockouts_ShouldRemoveInactiveAttemptRecords()
            throws Exception {

        // Arrange
        String key = "test@example.com_127.0.0.1";

        loginAttemptService.recordFailedAttempt(key);

        Field field = LoginAttemptService.class.getDeclaredField("loginAttempts");
        field.setAccessible(true);

        @SuppressWarnings("unchecked")
        ConcurrentMap<String, LoginAttempt> attempts =
                (ConcurrentMap<String, LoginAttempt>) field.get(loginAttemptService);

        attempts.get(key).setLastAttemptTime(
                LocalDateTime.now().minusMinutes(16)
        );

        // Act
        loginAttemptService.cleanupExpiredLockouts();

        // Assert
        assertFalse(attempts.containsKey(key));
    }
    
    @Test
    void resetAttempts_ShouldNotThrowException_WhenKeyDoesNotExist() {
        // Arrange
        String key = "unknown@example.com_127.0.0.1";

        // Act & Assert
        assertDoesNotThrow(() -> loginAttemptService.resetAttempts(key));

        assertFalse(loginAttemptService.isLocked(key));
    }
}
