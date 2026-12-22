
package com.jobtrack.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobtrack.dto.request.ChangePasswordRequestDto;
import com.jobtrack.dto.response.MessageResponseDto;
import com.jobtrack.dto.response.UserResponseDto;
import com.jobtrack.service.UserService;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> getMyProfile(
            Authentication authentication) {

        UserResponseDto response =
                userService.getUserProfileByEmail(authentication.getName());

        return ResponseEntity.ok(response);
    }

    // Change logged-in user's password
    @PatchMapping("/me/change-password")
    public ResponseEntity<MessageResponseDto> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequestDto requestDto) {

        userService.changePassword(
                authentication.getName(),
                requestDto);

        MessageResponseDto response = new MessageResponseDto();
        response.setMessage("Password changed successfully");

        return ResponseEntity.ok(response);
    }
}
