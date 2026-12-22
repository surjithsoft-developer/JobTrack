package com.jobtrack.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.UserRequestDto;
import com.jobtrack.dto.request.ChangePasswordRequestDto;
import com.jobtrack.dto.request.UserProfileUpdateRequestDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.exception.EmailAlreadyExistsException;
import com.jobtrack.exception.InvalidPasswordException;
import com.jobtrack.mapper.UserMapper;
import com.jobtrack.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    public UserService(
            UserRepository userRepository,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService) {

        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public UserResponseDto registerUser(UserRequestDto requestDto) {

        String normalizedEmail = normalizeEmail(requestDto.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        User user = userMapper.toEntity(requestDto);

        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(requestDto.getPassword()));
        user.setRole("USER");
        user.setActive(true);

        User savedUser = userRepository.save(user);

        return userMapper.toResponseDto(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponseDto getUserProfileByEmail(String email) {

        String normalizedEmail = normalizeEmail(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return userMapper.toResponseDto(user);
    }

    @Transactional
    public UserResponseDto updateUserProfile(
            Long userId,
            UserProfileUpdateRequestDto requestDto) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        String normalizedEmail = normalizeEmail(requestDto.getEmail());

        boolean emailChanged =
                !user.getEmail().equalsIgnoreCase(normalizedEmail);

        if (emailChanged && userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        user.setFullName(requestDto.getFullName());
        user.setEmail(normalizedEmail);

        User updatedUser = userRepository.save(user);

        if (emailChanged) {
            refreshTokenService.revokeAllRefreshTokens(user);
        }

        return userMapper.toResponseDto(updatedUser);
    }

    @Transactional
    public void changePassword(
            String email,
            ChangePasswordRequestDto requestDto) {

        String normalizedEmail = normalizeEmail(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        String currentPassword = requestDto.getCurrentPassword();
        String newPassword = requestDto.getNewPassword();

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new InvalidPasswordException(
                    "Current password is incorrect");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new InvalidPasswordException(
                    "New password must be different from the current password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepository.save(user);

        refreshTokenService.revokeAllRefreshTokens(user);
    }
}