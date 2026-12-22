
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.jobtrack.entity.User;
import com.jobtrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private CustomUserDetailsService customUserDetailsService;

	private User user;

	@BeforeEach
	void setUp() {
		user = new User();
		user.setEmail("surjith@example.com");
		user.setPassword("encodedPassword");
		user.setRole("USER");
		user.setActive(true);
	}

	@Test
	void loadUserByUsername_ShouldLoadUserSuccessfully() {

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));

		UserDetails result = customUserDetailsService.loadUserByUsername("surjith@example.com");

		assertNotNull(result);
		assertEquals("surjith@example.com", result.getUsername());
		assertEquals("encodedPassword", result.getPassword());
		assertTrue(result.isEnabled());
		assertTrue(
				result.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_USER")));

		verify(userRepository).findByEmail("surjith@example.com");
	}

	@Test
	void loadUserByUsername_ShouldTrimAndLowercaseEmail() {

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));

		UserDetails result = customUserDetailsService.loadUserByUsername("  SURJITH@EXAMPLE.COM  ");

		assertNotNull(result);
		assertEquals("surjith@example.com", result.getUsername());

		verify(userRepository).findByEmail("surjith@example.com");
	}

	@Test
	void loadUserByUsername_ShouldDisableInactiveUser() {

		user.setActive(false);

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));

		UserDetails result = customUserDetailsService.loadUserByUsername("surjith@example.com");

		assertFalse(result.isEnabled());
	}

	@Test
	void loadUserByUsername_ShouldDisableUserWhenActiveIsNull() {

		user.setActive(null);

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));

		UserDetails result = customUserDetailsService.loadUserByUsername("surjith@example.com");

		assertFalse(result.isEnabled());
	}

	@Test
	void loadUserByUsername_ShouldThrowExceptionWhenUserNotFound() {

		when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

		assertThrows(UsernameNotFoundException.class,
				() -> customUserDetailsService.loadUserByUsername("unknown@example.com"));

		verify(userRepository).findByEmail("unknown@example.com");
	}

	@Test
	void loadUserByUsername_ShouldNotCallRepositoryWithUnnormalizedEmail() {

		when(userRepository.findByEmail("surjith@example.com")).thenReturn(Optional.of(user));

		customUserDetailsService.loadUserByUsername("  SURJITH@EXAMPLE.COM  ");

		verify(userRepository, times(1)).findByEmail("surjith@example.com");

		verifyNoMoreInteractions(userRepository);
	}
}
