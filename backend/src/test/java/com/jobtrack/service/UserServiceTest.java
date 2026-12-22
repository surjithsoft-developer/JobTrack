package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.jobtrack.dto.request.UserRequestDto;
import com.jobtrack.dto.request.UserProfileUpdateRequestDto;
import com.jobtrack.dto.request.ChangePasswordRequestDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.exception.EmailAlreadyExistsException;
import com.jobtrack.mapper.UserMapper;
import com.jobtrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserService userService;
    
    @Test
    void registerUser_ShouldRegisterUserSuccessfully() {
        UserRequestDto request = new UserRequestDto();
        request.setEmail("test@example.com");
        request.setPassword("Password123");

        User user = new User();
        User savedUser = new User();
        UserResponseDto response = new UserResponseDto();

        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
        when(userRepository.save(user)).thenReturn(savedUser);
        when(userMapper.toResponseDto(savedUser)).thenReturn(response);

        UserResponseDto result = userService.registerUser(request);

        assertSame(response, result);
        assertEquals("hashed-password", user.getPassword());
        assertEquals("USER", user.getRole());
        assertTrue(user.getActive());

        verify(userRepository).save(user);
    }
    
    @Test
    void registerUser_ShouldThrowException_WhenEmailAlreadyExists() {
        UserRequestDto request = new UserRequestDto();
        request.setEmail("test@example.com");

        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> userService.registerUser(request));

        verify(userMapper, never()).toEntity(any());
        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void getUserProfileByEmail_ShouldReturnProfile_WhenUserExists() {
        User user = new User();
        UserResponseDto response = new UserResponseDto();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(userMapper.toResponseDto(user)).thenReturn(response);

        UserResponseDto result =
                userService.getUserProfileByEmail("test@example.com");

        assertSame(response, result);
        verify(userMapper).toResponseDto(user);
    }
    
    @Test
    void getUserProfileByEmail_ShouldThrowException_WhenUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.getUserProfileByEmail("missing@example.com"));

        verify(userMapper, never()).toResponseDto(any());
    }
    @Test
    void updateUserProfile_ShouldUpdateProfileSuccessfully() {
        User user = new User();
        user.setEmail("old@example.com");

        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto();
        request.setFullName("Surjith K");
        request.setEmail("new@example.com");

        UserResponseDto response = new UserResponseDto();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponseDto(user)).thenReturn(response);

        UserResponseDto result = userService.updateUserProfile(1L, request);

        assertSame(response, result);
        assertEquals("Surjith K", user.getFullName());
        assertEquals("new@example.com", user.getEmail());

        verify(userRepository).save(user);
    }
    
    @Test
    void updateUserProfile_ShouldThrowException_WhenUserDoesNotExist() {
        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto();
        request.setFullName("Surjith K");
        request.setEmail("new@example.com");

        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> userService.updateUserProfile(1L, request));

        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void updateUserProfile_ShouldThrowException_WhenEmailAlreadyExists() {
        User user = new User();
        user.setEmail("old@example.com");

        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto();
        request.setFullName("Surjith K");
        request.setEmail("existing@example.com");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> userService.updateUserProfile(1L, request));

        verify(userRepository, never()).save(any(User.class));
    }
    
    @Test
    void updateUserProfile_ShouldAllowSameEmailIgnoringCase() {
        User user = new User();
        user.setEmail("test@example.com");

        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto();
        request.setFullName("Updated Name");
        request.setEmail("TEST@example.com");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponseDto(user)).thenReturn(new UserResponseDto());

        assertNotNull(userService.updateUserProfile(1L, request));

        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository).save(user);
    }
    
    @Test
    void changePassword_ShouldUpdatePasswordSuccessfully() {
        User user = new User();
        user.setPassword("old-hash");

        ChangePasswordRequestDto request = new ChangePasswordRequestDto();
        request.setCurrentPassword("OldPassword123");
        request.setNewPassword("NewPassword123");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassword123", "old-hash"))
                .thenReturn(true);
        when(passwordEncoder.encode("NewPassword123"))
                .thenReturn("new-hash");

        userService.changePassword("test@example.com", request);

        assertEquals("new-hash", user.getPassword());

        verify(userRepository).save(user);
        verify(refreshTokenService).revokeAllRefreshTokens(user);
    }
    
    @Test
    void changePassword_ShouldThrowException_WhenCurrentPasswordIsIncorrect() {
        User user = new User();
        user.setPassword("old-hash");

        ChangePasswordRequestDto request = new ChangePasswordRequestDto();
        request.setCurrentPassword("WrongPassword");
        request.setNewPassword("NewPassword123");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "old-hash"))
                .thenReturn(false);

        assertThrows(RuntimeException.class,
                () -> userService.changePassword("test@example.com", request));

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(refreshTokenService);
    }
    @Test
    void changePassword_ShouldThrowException_WhenUserDoesNotExist() {
        ChangePasswordRequestDto request = new ChangePasswordRequestDto();
        request.setCurrentPassword("OldPassword123");
        request.setNewPassword("NewPassword123");

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> userService.changePassword("missing@example.com", request));

        verifyNoInteractions(passwordEncoder, refreshTokenService);
        verify(userRepository, never()).save(any(User.class));
    }
    @Test
    void changePassword_ShouldNotRevokeTokens_WhenPasswordEncodingFails() {
        User user = new User();
        user.setPassword("old-hash");

        ChangePasswordRequestDto request = new ChangePasswordRequestDto();
        request.setCurrentPassword("OldPassword123");
        request.setNewPassword("NewPassword123");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassword123", "old-hash"))
                .thenReturn(true);
        when(passwordEncoder.encode("NewPassword123"))
                .thenThrow(new RuntimeException("Encoding failed"));

        assertThrows(RuntimeException.class,
                () -> userService.changePassword("test@example.com", request));

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(refreshTokenService);
    }
    
    
    
    
    
    
    
    
}