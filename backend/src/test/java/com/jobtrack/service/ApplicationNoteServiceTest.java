
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jobtrack.dto.request.ApplicationNoteRequestDto;
import com.jobtrack.dto.response.ApplicationNoteResponseDto;
import com.jobtrack.entity.ApplicationNote;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.ApplicationNoteMapper;
import com.jobtrack.repository.ApplicationNoteRepository;
import com.jobtrack.repository.JobApplicationRepository;

@ExtendWith(MockitoExtension.class)
class ApplicationNoteServiceTest {

	@Mock
	private ApplicationNoteRepository noteRepository;

	@Mock
	private JobApplicationRepository jobApplicationRepository;

	@Mock
	private ApplicationNoteMapper noteMapper;

	@InjectMocks
	private ApplicationNoteService applicationNoteService;

	private User user;
	private User anotherUser;
	private JobApplication application;
	private JobApplication anotherApplication;
	private ApplicationNote note;
	private ApplicationNoteRequestDto requestDto;

	@BeforeEach
	void setUp() {
		user = new User();
		user.setId(1L);

		anotherUser = new User();
		anotherUser.setId(2L);

		application = new JobApplication();
		application.setId(10L);
		application.setUser(user);

		anotherApplication = new JobApplication();
		anotherApplication.setId(20L);
		anotherApplication.setUser(anotherUser);

		note = new ApplicationNote();
		note.setId(100L);
		note.setApplication(application);
		note.setContent("Initial note");

		requestDto = mock(ApplicationNoteRequestDto.class);
	}

	private ApplicationNoteResponseDto mockResponse(ApplicationNote activityNote) {
		ApplicationNoteResponseDto response = mock(ApplicationNoteResponseDto.class);

		when(noteMapper.toResponseDto(activityNote)).thenReturn(response);

		return response;
	}

	// CREATE NOTE

	@Test
	void createNote_ShouldCreateSuccessfully() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		ApplicationNoteResponseDto response = mockResponse(note);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
		when(noteMapper.toEntity(requestDto)).thenReturn(note);
		when(noteRepository.save(note)).thenReturn(note);

		ApplicationNoteResponseDto result = applicationNoteService.createNote(1L, requestDto);

		assertSame(response, result);
		assertSame(application, note.getApplication());

		verify(noteRepository).save(note);
		verify(response).setApplicationId(10L);
	}

	@Test
	void createNote_ShouldThrowException_WhenApplicationDoesNotExist() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.createNote(1L, requestDto));

		verify(noteMapper, never()).toEntity(any());
		verify(noteRepository, never()).save(any());
	}

	@Test
	void createNote_ShouldThrowException_WhenApplicationBelongsToAnotherUser() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(anotherApplication));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.createNote(1L, requestDto));

		verify(noteRepository, never()).save(any());
	}

	@Test
	void createNote_ShouldThrowException_WhenApplicationIsDeleted() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		application.setDeletedAt(LocalDateTime.now());

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.createNote(1L, requestDto));

		verify(noteRepository, never()).save(any());
	}

	// GET NOTE BY ID

	@Test
	void getNoteById_ShouldReturnNoteSuccessfully() {
		ApplicationNoteResponseDto response = mockResponse(note);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		ApplicationNoteResponseDto result = applicationNoteService.getNoteById(100L, 1L);

		assertSame(response, result);
		verify(response).setApplicationId(10L);
	}

	@Test
	void getNoteById_ShouldThrowException_WhenNoteDoesNotExist() {
		when(noteRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNoteById(100L, 1L));

		verify(noteMapper, never()).toResponseDto(any());
	}

	@Test
	void getNoteById_ShouldThrowException_WhenNoteBelongsToAnotherUser() {
		note.setApplication(anotherApplication);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNoteById(100L, 1L));

		verify(noteMapper, never()).toResponseDto(any());
	}

	@Test
	void getNoteById_ShouldThrowException_WhenApplicationIsDeleted() {
		application.setDeletedAt(LocalDateTime.now());

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNoteById(100L, 1L));

		verify(noteMapper, never()).toResponseDto(any());
	}

	// GET NOTES BY APPLICATION

	@Test
	void getNotesByApplication_ShouldReturnNotesSuccessfully() {
		ApplicationNoteResponseDto response = mockResponse(note);

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
		when(noteRepository.findByApplicationId(10L)).thenReturn(List.of(note));

		List<ApplicationNoteResponseDto> result = applicationNoteService.getNotesByApplication(10L, 1L);

		assertEquals(1, result.size());
		assertSame(response, result.get(0));

		verify(noteRepository).findByApplicationId(10L);
	}

	@Test
	void getNotesByApplication_ShouldReturnEmptyList_WhenNoNotesExist() {
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
		when(noteRepository.findByApplicationId(10L)).thenReturn(List.of());

		List<ApplicationNoteResponseDto> result = applicationNoteService.getNotesByApplication(10L, 1L);

		assertTrue(result.isEmpty());
	}

	@Test
	void getNotesByApplication_ShouldThrowException_WhenApplicationDoesNotExist() {
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNotesByApplication(10L, 1L));

		verify(noteRepository, never()).findByApplicationId(any());
	}

	@Test
	void getNotesByApplication_ShouldThrowException_WhenApplicationBelongsToAnotherUser() {
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(anotherApplication));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNotesByApplication(10L, 1L));

		verify(noteRepository, never()).findByApplicationId(any());
	}

	@Test
	void getNotesByApplication_ShouldThrowException_WhenApplicationIsDeleted() {
		application.setDeletedAt(LocalDateTime.now());

		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.getNotesByApplication(10L, 1L));

		verify(noteRepository, never()).findByApplicationId(any());
	}

	// GET ALL USER NOTES

	@Test
	void getAllUserNotes_ShouldReturnActiveApplicationNotes() {
		ApplicationNote activeNote = new ApplicationNote();
		activeNote.setId(101L);
		activeNote.setApplication(application);

		ApplicationNote deletedApplicationNote = new ApplicationNote();
		deletedApplicationNote.setId(102L);
		deletedApplicationNote.setApplication(anotherApplication);

		anotherApplication.setDeletedAt(LocalDateTime.now());

		ApplicationNoteResponseDto response = mockResponse(activeNote);

		when(noteRepository.findByApplicationUserId(1L)).thenReturn(List.of(activeNote, deletedApplicationNote));

		List<ApplicationNoteResponseDto> result = applicationNoteService.getAllUserNotes(1L);

		assertEquals(1, result.size());
		assertSame(response, result.get(0));

		verify(noteMapper, never()).toResponseDto(deletedApplicationNote);
	}

	@Test
	void getAllUserNotes_ShouldReturnEmptyList_WhenNoNotesExist() {
		when(noteRepository.findByApplicationUserId(1L)).thenReturn(List.of());

		List<ApplicationNoteResponseDto> result = applicationNoteService.getAllUserNotes(1L);

		assertTrue(result.isEmpty());
	}

	// UPDATE NOTE

	@Test
	void updateNote_ShouldUpdateSuccessfully() {
		when(requestDto.getApplicationId()).thenReturn(10L);
		when(requestDto.getContent()).thenReturn("Updated note");

		ApplicationNoteResponseDto response = mockResponse(note);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
		when(noteRepository.save(note)).thenReturn(note);

		ApplicationNoteResponseDto result = applicationNoteService.updateNote(100L, 1L, requestDto);

		assertSame(response, result);
		assertEquals("Updated note", note.getContent());
		assertSame(application, note.getApplication());

		verify(noteRepository).save(note);
		verify(response).setApplicationId(10L);
	}

	@Test
	void updateNote_ShouldThrowException_WhenNoteDoesNotExist() {
		when(noteRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(jobApplicationRepository, never()).findById(any());
		verify(noteRepository, never()).save(any());
	}

	@Test
	void updateNote_ShouldThrowException_WhenNoteBelongsToAnotherUser() {
		note.setApplication(anotherApplication);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(jobApplicationRepository, never()).findById(any());
		verify(noteRepository, never()).save(any());
	}

	@Test
	void updateNote_ShouldThrowException_WhenNoteApplicationIsDeleted() {
		application.setDeletedAt(LocalDateTime.now());

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(jobApplicationRepository, never()).findById(any());
		verify(noteRepository, never()).save(any());
	}

	@Test
	void updateNote_ShouldThrowException_WhenNewApplicationDoesNotExist() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(noteRepository, never()).save(any());
	}

	@Test
	void updateNote_ShouldThrowException_WhenNewApplicationBelongsToAnotherUser() {
		when(requestDto.getApplicationId()).thenReturn(10L);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));
		when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(anotherApplication));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(noteRepository, never()).save(any());
	}

	@Test
	void updateNote_ShouldThrowException_WhenNewApplicationIsDeleted() {

		JobApplication deletedApplication = new JobApplication();
		deletedApplication.setId(30L);
		deletedApplication.setUser(user);
		deletedApplication.setDeletedAt(LocalDateTime.now());

		when(requestDto.getApplicationId()).thenReturn(30L);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		when(jobApplicationRepository.findById(30L)).thenReturn(Optional.of(deletedApplication));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.updateNote(100L, 1L, requestDto));

		verify(noteRepository, never()).save(any());
	}

	// DELETE NOTE

	@Test
	void deleteNote_ShouldDeleteSuccessfully() {
		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertDoesNotThrow(() -> applicationNoteService.deleteNote(100L, 1L));

		verify(noteRepository).delete(note);
	}

	@Test
	void deleteNote_ShouldThrowException_WhenNoteDoesNotExist() {
		when(noteRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.deleteNote(100L, 1L));

		verify(noteRepository, never()).delete(any());
	}

	@Test
	void deleteNote_ShouldThrowException_WhenNoteBelongsToAnotherUser() {
		note.setApplication(anotherApplication);

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.deleteNote(100L, 1L));

		verify(noteRepository, never()).delete(any());
	}

	@Test
	void deleteNote_ShouldThrowException_WhenApplicationIsDeleted() {
		application.setDeletedAt(LocalDateTime.now());

		when(noteRepository.findById(100L)).thenReturn(Optional.of(note));

		assertThrows(ResourceNotFoundException.class, () -> applicationNoteService.deleteNote(100L, 1L));

		verify(noteRepository, never()).delete(any());
	}
}
