package com.jobtrack.service;

import java.time.LocalDateTime;

public class LoginAttempt {

	private int attempts;
	private LocalDateTime lastAttemptTime;
	private LocalDateTime lockedUntil;

	public synchronized int getAttempts() {
		return attempts;
	}

	public synchronized void setAttempts(int attempts) {
		this.attempts = attempts;
	}

	public synchronized LocalDateTime getLastAttemptTime() {
		return lastAttemptTime;
	}

	public synchronized void setLastAttemptTime(LocalDateTime lastAttemptTime) {
		this.lastAttemptTime = lastAttemptTime;
	}

	public synchronized LocalDateTime getLockedUntil() {
		return lockedUntil;
	}

	public synchronized void setLockedUntil(LocalDateTime lockedUntil) {
		this.lockedUntil = lockedUntil;
	}
}