
package com.jobtrack.controller;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.jobtrack.dto.request.ReminderRequestDto;
import com.jobtrack.dto.response.ReminderResponseDto;
import com.jobtrack.service.ReminderService;

@RestController
@RequestMapping("/api/v1/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<ReminderResponseDto> createReminder(
            @PathVariable Long userId,
            @Valid @RequestBody ReminderRequestDto dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reminderService.createReminder(userId, dto));
    }

    @GetMapping("/{reminderId}/user/{userId}")
    public ResponseEntity<ReminderResponseDto> getReminderById(
            @PathVariable Long reminderId,
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                reminderService.getReminderById(reminderId, userId));
    }

    @GetMapping("/application/{applicationId}/user/{userId}")
    public ResponseEntity<List<ReminderResponseDto>> getRemindersByApplication(
            @PathVariable Long applicationId,
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                reminderService.getRemindersByApplication(applicationId, userId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReminderResponseDto>> getAllUserReminders(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                reminderService.getAllUserReminders(userId));
    }

    @PutMapping("/{reminderId}/user/{userId}")
    public ResponseEntity<ReminderResponseDto> updateReminder(
            @PathVariable Long reminderId,
            @PathVariable Long userId,
            @Valid @RequestBody ReminderRequestDto dto) {

        return ResponseEntity.ok(
                reminderService.updateReminder(reminderId, userId, dto));
    }

    @PatchMapping("/{reminderId}/user/{userId}/completion")
    public ResponseEntity<ReminderResponseDto> updateReminderCompletion(
            @PathVariable Long reminderId,
            @PathVariable Long userId,
            @RequestParam boolean completed) {

        return ResponseEntity.ok(
                reminderService.updateReminderCompletion(reminderId, userId, completed));
    }

    @DeleteMapping("/{reminderId}/user/{userId}")
    public ResponseEntity<Void> deleteReminder(
            @PathVariable Long reminderId,
            @PathVariable Long userId) {

        reminderService.deleteReminder(reminderId, userId);

        return ResponseEntity.noContent().build();
    }
}
