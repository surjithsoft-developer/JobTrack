
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForgotPasswordRateLimiterTest {

	private ForgotPasswordRateLimiter rateLimiter;

	@BeforeEach
	void setUp() {
		rateLimiter = new ForgotPasswordRateLimiter();
	}

	@Test
	void isAllowed_ShouldAllowFirstThreeRequests() {

		String ipAddress = "192.168.1.10";

		assertTrue(rateLimiter.isAllowed(ipAddress));
		assertTrue(rateLimiter.isAllowed(ipAddress));
		assertTrue(rateLimiter.isAllowed(ipAddress));
	}

	@Test
	void isAllowed_ShouldRejectFourthRequestWithinLimitWindow() {

		String ipAddress = "192.168.1.20";

		assertTrue(rateLimiter.isAllowed(ipAddress));
		assertTrue(rateLimiter.isAllowed(ipAddress));
		assertTrue(rateLimiter.isAllowed(ipAddress));

		assertFalse(rateLimiter.isAllowed(ipAddress));
	}

	@Test
	void isAllowed_ShouldMaintainIndependentBucketsForDifferentIpAddresses() {

		String firstIp = "192.168.1.30";
		String secondIp = "192.168.1.40";

		assertTrue(rateLimiter.isAllowed(firstIp));
		assertTrue(rateLimiter.isAllowed(firstIp));
		assertTrue(rateLimiter.isAllowed(firstIp));

		assertFalse(rateLimiter.isAllowed(firstIp));

		// A different IP should have its own fresh bucket.
		assertTrue(rateLimiter.isAllowed(secondIp));
		assertTrue(rateLimiter.isAllowed(secondIp));
		assertTrue(rateLimiter.isAllowed(secondIp));
	}
}
