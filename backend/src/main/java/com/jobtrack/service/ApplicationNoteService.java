
package com.jobtrack.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.request.ApplicationNoteRequestDto;
import com.jobtrack.dto.response.ApplicationNoteResponseDto;
import com.jobtrack.entity.ApplicationNote;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ApplicationNoteMapper;
import com.jobtrack.repository.ApplicationNoteRepository;
import com.jobtrack.repository.JobApplicationRepository;

@Service
public class ApplicationNoteService {

	private final ApplicationNoteRepository noteRepository;
	private final JobApplicationRepository jobApplicationRepository;
	private final ApplicationNoteMapper noteMapper;

	public ApplicationNoteService(ApplicationNoteRepository noteRepository,
			JobApplicationRepository jobApplicationRepository, ApplicationNoteMapper noteMapper) {

		this.noteRepository = noteRepository;
		this.jobApplicationRepository = jobApplicationRepository;
		this.noteMapper = noteMapper;
	}

	@Transactional
	public ApplicationNoteResponseDto createNote(Long userId, ApplicationNoteRequestDto requestDto) {

		JobApplication application = getOwnedApplication(requestDto.getApplicationId(), userId);

		ApplicationNote note = noteMapper.toEntity(requestDto);
		note.setApplication(application);

		ApplicationNote savedNote = noteRepository.save(note);

		return mapToResponse(savedNote);
	}

	@Transactional(readOnly = true)
	public ApplicationNoteResponseDto getNoteById(Long noteId, Long userId) {

		ApplicationNote note = getOwnedNote(noteId, userId);

		return mapToResponse(note);
	}

	@Transactional(readOnly = true)
	public List<ApplicationNoteResponseDto> getNotesByApplication(Long applicationId, Long userId) {

		getOwnedApplication(applicationId, userId);

		return noteRepository.findByApplicationId(applicationId).stream().map(this::mapToResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<ApplicationNoteResponseDto> getAllUserNotes(Long userId) {

		return noteRepository.findByApplicationUserId(userId).stream()
				.filter(note -> note.getApplication().getDeletedAt() == null).map(this::mapToResponse).toList();
	}

	@Transactional
	public ApplicationNoteResponseDto updateNote(Long noteId, Long userId, ApplicationNoteRequestDto requestDto) {

		ApplicationNote note = getOwnedNote(noteId, userId);

		JobApplication application = getOwnedApplication(requestDto.getApplicationId(), userId);

		note.setApplication(application);
		note.setContent(requestDto.getContent());

		ApplicationNote updatedNote = noteRepository.save(note);

		return mapToResponse(updatedNote);
	}

	@Transactional
	public void deleteNote(Long noteId, Long userId) {

		ApplicationNote note = getOwnedNote(noteId, userId);

		noteRepository.delete(note);
	}

	private ApplicationNote getOwnedNote(Long noteId, Long userId) {

		ApplicationNote note = noteRepository.findById(noteId)
				.orElseThrow(() -> new ResourceNotFoundException("Note not found"));

		if (!note.getApplication().getUser().getId().equals(userId) || note.getApplication().getDeletedAt() != null) {

			throw new ResourceNotFoundException("Note not found");
		}

		return note;
	}

	private JobApplication getOwnedApplication(Long applicationId, Long userId) {

		JobApplication application = jobApplicationRepository.findById(applicationId)
				.orElseThrow(() -> new ResourceNotFoundException("Application not found"));

		if (!application.getUser().getId().equals(userId) || application.getDeletedAt() != null) {

			throw new ResourceNotFoundException("Application not found");
		}

		return application;
	}

	private ApplicationNoteResponseDto mapToResponse(ApplicationNote note) {

		ApplicationNoteResponseDto response = noteMapper.toResponseDto(note);

		response.setApplicationId(note.getApplication().getId());

		return response;
	}
}
