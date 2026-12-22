package com.jobtrack.service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptService {

	private final ConcurrentMap<String, LoginAttempt> loginAttempts = new ConcurrentHashMap<>();
	private static final int MAX_ATTEMPTS = 5;

	private static final long LOCKOUT_DURATION_MINUTES = 15;

	public boolean isLocked(String key) {

		LoginAttempt loginAttempt = loginAttempts.get(key);

		if (loginAttempt == null) {
			return false;
		}

		synchronized (loginAttempt) {

			LocalDateTime lockedUntil = loginAttempt.getLockedUntil();

			if (lockedUntil == null) {
				return false;
			}

			if (LocalDateTime.now().isBefore(lockedUntil)) {
				return true;
			}

			// Lockout period has expired
			loginAttempts.remove(key, loginAttempt);

			return false;
		}
	}

	public void recordFailedAttempt(String key) {

		loginAttempts.compute(key, (k, loginAttempt) -> {

			if (loginAttempt == null) {
				loginAttempt = new LoginAttempt();
			}

			synchronized (loginAttempt) {

				LocalDateTime now = LocalDateTime.now();
				LocalDateTime lastAttempt = loginAttempt.getLastAttemptTime();

				// Reset attempts after 15 minutes of inactivity
				if (lastAttempt != null && lastAttempt.plusMinutes(15).isBefore(now)) {
					loginAttempt.setAttempts(0);
				}

				int failedAttempts = loginAttempt.getAttempts() + 1;

				loginAttempt.setAttempts(failedAttempts);
				loginAttempt.setLastAttemptTime(now);

				if (failedAttempts >= MAX_ATTEMPTS) {
					loginAttempt.setLockedUntil(now.plusMinutes(LOCKOUT_DURATION_MINUTES));
				}
			}

			return loginAttempt;
		});
	}

	public void resetAttempts(String key) {
		loginAttempts.remove(key);
	}

	@Scheduled(fixedRate = 60000)
	public void cleanupExpiredLockouts() {

		LocalDateTime now = LocalDateTime.now();

		loginAttempts.forEach((key, loginAttempt) -> {

			synchronized (loginAttempt) {

				LocalDateTime lockedUntil = loginAttempt.getLockedUntil();
				LocalDateTime lastAttempt = loginAttempt.getLastAttemptTime();

				// Remove expired lockouts
				if (lockedUntil != null && !now.isBefore(lockedUntil)) {
					loginAttempts.remove(key, loginAttempt);
				}

				// Remove inactive failed-attempt records
				else if (lockedUntil == null && lastAttempt != null && !now.isBefore(lastAttempt.plusMinutes(15))) {

					loginAttempts.remove(key, loginAttempt);
				}
			}
		});
	}

}
