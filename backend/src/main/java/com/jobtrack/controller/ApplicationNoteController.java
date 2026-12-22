
package com.jobtrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.jobtrack.dto.request.ApplicationNoteRequestDto;
import com.jobtrack.dto.response.ApplicationNoteResponseDto;
import com.jobtrack.service.ApplicationNoteService;

@RestController
@RequestMapping("/api/v1/notes")
public class ApplicationNoteController {

	private final ApplicationNoteService noteService;

	public ApplicationNoteController(ApplicationNoteService noteService) {
		this.noteService = noteService;
	}

	@PostMapping("/user/{userId}")
	public ResponseEntity<ApplicationNoteResponseDto> createNote(@PathVariable Long userId,
			@Valid @RequestBody ApplicationNoteRequestDto requestDto) {

		return ResponseEntity.status(HttpStatus.CREATED).body(noteService.createNote(userId, requestDto));
	}

	@GetMapping("/{noteId}/user/{userId}")
	public ResponseEntity<ApplicationNoteResponseDto> getNoteById(@PathVariable Long noteId,
			@PathVariable Long userId) {

		return ResponseEntity.ok(noteService.getNoteById(noteId, userId));
	}

	@GetMapping("/application/{applicationId}/user/{userId}")
	public ResponseEntity<List<ApplicationNoteResponseDto>> getNotesByApplication(@PathVariable Long applicationId,
			@PathVariable Long userId) {

		return ResponseEntity.ok(noteService.getNotesByApplication(applicationId, userId));
	}

	@GetMapping("/user/{userId}")
	public ResponseEntity<List<ApplicationNoteResponseDto>> getAllUserNotes(@PathVariable Long userId) {

		return ResponseEntity.ok(noteService.getAllUserNotes(userId));
	}

	@PutMapping("/{noteId}/user/{userId}")
	public ResponseEntity<ApplicationNoteResponseDto> updateNote(@PathVariable Long noteId, @PathVariable Long userId,
			@Valid @RequestBody ApplicationNoteRequestDto requestDto) {

		return ResponseEntity.ok(noteService.updateNote(noteId, userId, requestDto));
	}

	@DeleteMapping("/{noteId}/user/{userId}")
	public ResponseEntity<Void> deleteNote(@PathVariable Long noteId, @PathVariable Long userId) {

		noteService.deleteNote(noteId, userId);

		return ResponseEntity.noContent().build();
	}
}
