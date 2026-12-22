
package com.jobtrack.service;

import org.springframework.security.authentication.AuthenticationManager;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.jobtrack.dto.request.LoginRequestDto;
import com.jobtrack.dto.response.AuthResponseDto;
import com.jobtrack.security.JwtService;

import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;
import com.jobtrack.service.RefreshTokenService;
import com.jobtrack.entity.RefreshToken;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.BadCredentialsException;
import com.jobtrack.exception.LoginTemporarilyLockedException;
import java.util.Locale;

@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final UserRepository userRepository;
	private final RefreshTokenService refreshTokenService;
	private final LoginAttemptService loginAttemptService;

	public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
			UserRepository userRepository, RefreshTokenService refreshTokenService,
			LoginAttemptService loginAttemptService) {

		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.userRepository = userRepository;
		this.refreshTokenService = refreshTokenService;
		this.loginAttemptService = loginAttemptService;
	}

	public AuthResponseDto login(LoginRequestDto requestDto, String ipAddress) {

		String email = requestDto.getEmail().trim().toLowerCase(Locale.ROOT);
		String key = email + "_" + ipAddress;

		// Check whether this email and IP combination is locked
		if (loginAttemptService.isLocked(key)) {
			throw new LoginTemporarilyLockedException(
					"Too many failed login attempts. Please try again after 15 minutes.");
		}

		Authentication authentication;

		try {
			authentication = authenticationManager
					.authenticate(new UsernamePasswordAuthenticationToken(email, requestDto.getPassword()));
		} catch (BadCredentialsException ex) {
			loginAttemptService.recordFailedAttempt(key);
			throw ex;
		}

		// Reset failed attempts after successful authentication
		loginAttemptService.resetAttempts(key);

		String authenticatedEmail = authentication.getName();

		User user = userRepository.findByEmail(authenticatedEmail)
				.orElseThrow(() -> new RuntimeException("User not found"));

		String accessToken = jwtService.generateAccessToken(authenticatedEmail);
		String refreshToken = refreshTokenService.createRefreshToken(user);

		return new AuthResponseDto(accessToken, refreshToken);
	}

	@Transactional
	public AuthResponseDto refresh(String rawToken) {

		// Validate existing refresh token
		RefreshToken oldToken = refreshTokenService.validateRefreshToken(rawToken)
				.orElseThrow(() -> new RuntimeException("Invalid or expired refresh token"));

		// Get associated user
		User user = oldToken.getUser();

		// Revoke old refresh token
		refreshTokenService.revokeRefreshToken(rawToken);

		// Generate new access token
		String accessToken = jwtService.generateAccessToken(user.getEmail());

		// Generate new refresh token
		String newRefreshToken = refreshTokenService.createRefreshToken(user);

		// Return new token pair
		return new AuthResponseDto(accessToken, newRefreshToken);
	}

	public void logout(String rawToken) {
		refreshTokenService.revokeRefreshToken(rawToken);
	}

	public void logoutAll(String email) {

		User user = userRepository.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

		refreshTokenService.revokeAllRefreshTokens(user);
	}
}
