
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

import com.jobtrack.dto.request.InterviewRequestDto;
import com.jobtrack.dto.request.InterviewStatusUpdateRequestDto;
import com.jobtrack.dto.response.InterviewResponseDto;
import com.jobtrack.entity.Interview;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.InterviewMapper;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.JobApplicationRepository;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private InterviewMapper interviewMapper;

    @InjectMocks
    private InterviewService interviewService;

    private User user;
    private JobApplication application;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);

        application = new JobApplication();
        application.setId(100L);
        application.setUser(user);
        application.setJobTitle("Java Developer");
        application.setStatus("APPLIED");
    }

    private Interview createInterview() {
        Interview interview = new Interview();
        interview.setId(10L);
        interview.setApplication(application);
        interview.setStatus("SCHEDULED");
        return interview;
    }

    private InterviewRequestDto createRequest() {
        return mock(InterviewRequestDto.class);
    }

    private InterviewRequestDto createRequest(Long applicationId) {
        InterviewRequestDto request = createRequest();
        when(request.getApplicationId()).thenReturn(applicationId);
        return request;
    }

    private InterviewResponseDto mockResponse() {
        return mock(InterviewResponseDto.class);
    }

    // CREATE INTERVIEW

    @Test
    void createInterview_ShouldCreateSuccessfully() {
        InterviewRequestDto request = createRequest(100L);
        Interview interview = new Interview();
        Interview savedInterview = createInterview();
        InterviewResponseDto response = mockResponse();

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewMapper.toEntity(request)).thenReturn(interview);
        when(interviewRepository.save(interview)).thenReturn(savedInterview);
        when(interviewMapper.toResponseDto(savedInterview)).thenReturn(response);

        InterviewResponseDto result = interviewService.createInterview(1L, request);

        assertSame(response, result);
        assertEquals(application, interview.getApplication());
        assertEquals("SCHEDULED", interview.getStatus());
        assertEquals("INTERVIEW", application.getStatus());

        verify(interviewRepository).save(interview);
    }

    @Test
    void createInterview_ShouldSetScheduledStatusByDefault() {
        InterviewRequestDto request = createRequest(100L);
        Interview interview = new Interview();

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewMapper.toEntity(request)).thenReturn(interview);
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.createInterview(1L, request);

        assertEquals("SCHEDULED", interview.getStatus());
    }

    @Test
    void createInterview_ShouldChangeApplicationStatusToInterview_WhenStatusIsApplied() {
        InterviewRequestDto request = createRequest(100L);
        Interview interview = new Interview();

        application.setStatus("APPLIED");

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewMapper.toEntity(request)).thenReturn(interview);
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.createInterview(1L, request);

        assertEquals("INTERVIEW", application.getStatus());
    }

    @Test
    void createInterview_ShouldPreserveApplicationStatus_WhenAlreadyInterview() {
        InterviewRequestDto request = createRequest(100L);
        Interview interview = new Interview();

        application.setStatus("INTERVIEW");

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewMapper.toEntity(request)).thenReturn(interview);
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.createInterview(1L, request);

        assertEquals("INTERVIEW", application.getStatus());
    }

    @Test
    void createInterview_ShouldPreserveApplicationStatus_WhenOffer() {
        InterviewRequestDto request = createRequest(100L);
        Interview interview = new Interview();

        application.setStatus("OFFER");

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewMapper.toEntity(request)).thenReturn(interview);
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.createInterview(1L, request);

        assertEquals("OFFER", application.getStatus());
    }

    @Test
    void createInterview_ShouldThrowException_WhenApplicationDoesNotExist() {
        InterviewRequestDto request = createRequest(100L);

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.createInterview(1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void createInterview_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        InterviewRequestDto request = createRequest(100L);

        User anotherUser = new User();
        anotherUser.setId(2L);
        application.setUser(anotherUser);

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.createInterview(1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void createInterview_ShouldRejectAccess_WhenApplicationIsDeleted() {
        InterviewRequestDto request = createRequest(100L);
        application.setDeletedAt(LocalDateTime.now());

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.createInterview(1L, request));

        verify(interviewRepository, never()).save(any());
    }

    // GET INTERVIEW BY ID

    @Test
    void getInterviewById_ShouldReturnInterview_WhenOwnedByUser() {
        Interview interview = createInterview();
        InterviewResponseDto response = mockResponse();

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(interviewMapper.toResponseDto(interview)).thenReturn(response);

        assertSame(response, interviewService.getInterviewById(10L, 1L));
    }

    @Test
    void getInterviewById_ShouldThrowException_WhenInterviewDoesNotExist() {
        when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.getInterviewById(10L, 1L));

        verify(interviewMapper, never()).toResponseDto(any());
    }

    @Test
    void getInterviewById_ShouldRejectAccess_WhenInterviewBelongsToAnotherUser() {
        Interview interview = createInterview();

        User anotherUser = new User();
        anotherUser.setId(2L);

        JobApplication anotherApplication = new JobApplication();
        anotherApplication.setUser(anotherUser);
        interview.setApplication(anotherApplication);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.getInterviewById(10L, 1L));

        verify(interviewMapper, never()).toResponseDto(any());
    }

    @Test
    void getInterviewById_ShouldRejectAccess_WhenApplicationIsDeleted() {
        Interview interview = createInterview();
        application.setDeletedAt(LocalDateTime.now());

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.getInterviewById(10L, 1L));
    }

    // GET INTERVIEWS BY APPLICATION

    @Test
    void getInterviewsByApplication_ShouldReturnInterviews() {
        Interview interview = createInterview();

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewRepository
                .findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(100L, 1L))
                .thenReturn(List.of(interview));
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        List<InterviewResponseDto> result =
                interviewService.getInterviewsByApplication(100L, 1L);

        assertEquals(1, result.size());

        verify(interviewRepository)
                .findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(100L, 1L);
    }

    @Test
    void getInterviewsByApplication_ShouldReturnEmptyList_WhenNoInterviewsExist() {
        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewRepository
                .findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(100L, 1L))
                .thenReturn(List.of());

        List<InterviewResponseDto> result =
                interviewService.getInterviewsByApplication(100L, 1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getInterviewsByApplication_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        User anotherUser = new User();
        anotherUser.setId(2L);
        application.setUser(anotherUser);

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.getInterviewsByApplication(100L, 1L));

        verify(interviewRepository, never())
                .findByApplication_IdAndApplication_User_IdAndApplication_DeletedAtIsNull(any(), any());
    }

    @Test
    void getInterviewsByApplication_ShouldThrowException_WhenApplicationDoesNotExist() {
        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.getInterviewsByApplication(100L, 1L));

        verifyNoInteractions(interviewRepository);
    }

    // GET INTERVIEWS BY STATUS

    @Test
    void getInterviewsByStatus_ShouldReturnMatchingInterviews() {
        Interview interview = createInterview();

        when(interviewRepository
                .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(1L, "SCHEDULED"))
                .thenReturn(List.of(interview));
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        List<InterviewResponseDto> result =
                interviewService.getInterviewsByStatus(1L, "SCHEDULED");

        assertEquals(1, result.size());

        verify(interviewRepository)
                .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(1L, "SCHEDULED");
    }

    @Test
    void getInterviewsByStatus_ShouldReturnEmptyList_WhenNoMatchesExist() {
        when(interviewRepository
                .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(1L, "CANCELLED"))
                .thenReturn(List.of());

        List<InterviewResponseDto> result =
                interviewService.getInterviewsByStatus(1L, "CANCELLED");

        assertTrue(result.isEmpty());
    }

    // UPDATE INTERVIEW

    @Test
    void updateInterview_ShouldUpdateSuccessfully() {
        Interview interview = createInterview();
        InterviewRequestDto request = createRequest(100L);
        InterviewResponseDto response = mockResponse();

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(response);

        InterviewResponseDto result =
                interviewService.updateInterview(10L, 1L, request);

        assertSame(response, result);
        verify(interviewRepository).save(interview);
    }

    @Test
    void updateInterview_ShouldPreserveExistingStatus() {
        Interview interview = createInterview();
        InterviewRequestDto request = createRequest(100L);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(application));
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.updateInterview(10L, 1L, request);

        assertEquals("SCHEDULED", interview.getStatus());
    }

    @Test
    void updateInterview_ShouldThrowException_WhenInterviewDoesNotExist() {
        InterviewRequestDto request = createRequest();

        when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterview(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterview_ShouldRejectAccess_WhenInterviewBelongsToAnotherUser() {
        Interview interview = createInterview();

        User anotherUser = new User();
        anotherUser.setId(2L);

        JobApplication anotherApplication = new JobApplication();
        anotherApplication.setUser(anotherUser);
        interview.setApplication(anotherApplication);

        InterviewRequestDto request = createRequest();

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterview(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterview_ShouldThrowException_WhenTargetApplicationDoesNotExist() {
        Interview interview = createInterview();
        InterviewRequestDto request = createRequest(200L);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterview(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterview_ShouldRejectAccess_WhenTargetApplicationBelongsToAnotherUser() {
        Interview interview = createInterview();
        InterviewRequestDto request = createRequest(200L);

        User anotherUser = new User();
        anotherUser.setId(2L);

        JobApplication anotherApplication = new JobApplication();
        anotherApplication.setId(200L);
        anotherApplication.setUser(anotherUser);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(anotherApplication));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterview(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterview_ShouldReject_WhenInterviewIsCompleted() {
        Interview interview = createInterview();
        interview.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.updateInterview(10L, 1L, createRequest()));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterview_ShouldReject_WhenInterviewIsCancelled() {
        Interview interview = createInterview();
        interview.setStatus("CANCELLED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.updateInterview(10L, 1L, createRequest()));

        verify(interviewRepository, never()).save(any());
    }

    // UPDATE INTERVIEW STATUS

    @Test
    void updateInterviewStatus_ShouldUpdateToCompleted() {
        Interview interview = createInterview();

        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        InterviewResponseDto result =
                interviewService.updateInterviewStatus(10L, 1L, request);

        assertNotNull(result);
        assertEquals("COMPLETED", interview.getStatus());
        verify(interviewRepository).save(interview);
    }

    @Test
    void updateInterviewStatus_ShouldUpdateToCancelled() {
        Interview interview = createInterview();

        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("CANCELLED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));
        when(interviewRepository.save(interview)).thenReturn(interview);
        when(interviewMapper.toResponseDto(interview)).thenReturn(mockResponse());

        interviewService.updateInterviewStatus(10L, 1L, request);

        assertEquals("CANCELLED", interview.getStatus());
        verify(interviewRepository).save(interview);
    }

    @Test
    void updateInterviewStatus_ShouldReject_WhenAlreadyCompleted() {
        Interview interview = createInterview();
        interview.setStatus("COMPLETED");

        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("CANCELLED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.updateInterviewStatus(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterviewStatus_ShouldReject_WhenAlreadyCancelled() {
        Interview interview = createInterview();
        interview.setStatus("CANCELLED");

        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.updateInterviewStatus(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterviewStatus_ShouldThrowException_WhenInterviewDoesNotExist() {
        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterviewStatus(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    @Test
    void updateInterviewStatus_ShouldRejectAccess_WhenInterviewBelongsToAnotherUser() {
        Interview interview = createInterview();

        User anotherUser = new User();
        anotherUser.setId(2L);

        JobApplication anotherApplication = new JobApplication();
        anotherApplication.setUser(anotherUser);
        interview.setApplication(anotherApplication);

        InterviewStatusUpdateRequestDto request = new InterviewStatusUpdateRequestDto();
        request.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.updateInterviewStatus(10L, 1L, request));

        verify(interviewRepository, never()).save(any());
    }

    // DELETE INTERVIEW

    @Test
    void deleteInterview_ShouldDeleteSuccessfully_WhenOwnedByUser() {
        Interview interview = createInterview();

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertDoesNotThrow(() -> interviewService.deleteInterview(10L, 1L));

        verify(interviewRepository).delete(interview);
    }

    @Test
    void deleteInterview_ShouldThrowException_WhenInterviewDoesNotExist() {
        when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.deleteInterview(10L, 1L));

        verify(interviewRepository, never()).delete(any());
    }

    @Test
    void deleteInterview_ShouldRejectAccess_WhenInterviewBelongsToAnotherUser() {
        Interview interview = createInterview();

        User anotherUser = new User();
        anotherUser.setId(2L);

        JobApplication anotherApplication = new JobApplication();
        anotherApplication.setUser(anotherUser);
        interview.setApplication(anotherApplication);

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(ResourceNotFoundException.class,
                () -> interviewService.deleteInterview(10L, 1L));

        verify(interviewRepository, never()).delete(any());
    }

    @Test
    void deleteInterview_ShouldReject_WhenInterviewIsCompleted() {
        Interview interview = createInterview();
        interview.setStatus("COMPLETED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.deleteInterview(10L, 1L));

        verify(interviewRepository, never()).delete(any());
    }

    @Test
    void deleteInterview_ShouldReject_WhenInterviewIsCancelled() {
        Interview interview = createInterview();
        interview.setStatus("CANCELLED");

        when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

        assertThrows(IllegalStateException.class,
                () -> interviewService.deleteInterview(10L, 1L));

        verify(interviewRepository, never()).delete(any());
    }
}
