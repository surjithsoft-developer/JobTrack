
package com.jobtrack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jobtrack.dto.request.JobApplicationRequestDto;
import com.jobtrack.dto.response.JobApplicationResponseDto;
import com.jobtrack.entity.ApplicationStatusHistory;
import com.jobtrack.entity.Company;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.entity.User;
import com.jobtrack.exception.ResourceNotFoundException;
import com.jobtrack.mapper.JobApplicationMapper;
import com.jobtrack.repository.ApplicationStatusHistoryRepository;
import com.jobtrack.repository.CompanyRepository;
import com.jobtrack.repository.JobApplicationRepository;
import com.jobtrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private ApplicationStatusHistoryRepository statusHistoryRepository;

    @Mock
    private JobApplicationMapper jobApplicationMapper;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private JobApplicationService jobApplicationService;

    private JobApplication createOwnedApplication(Long userId) {
        User user = new User();
        user.setId(userId);

        JobApplication application = new JobApplication();
        application.setUser(user);
        application.setStatus("APPLIED");

        return application;
    }

    @Test
    void createApplication_ShouldCreateSuccessfully() {
        User user = new User();
        user.setId(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        JobApplication application = new JobApplication();
        application.setStatus("APPLIED");

        JobApplicationResponseDto response = new JobApplicationResponseDto();

        when(request.getCompanyId()).thenReturn(null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jobApplicationMapper.toEntity(request)).thenReturn(application);
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application)).thenReturn(response);

        JobApplicationResponseDto result =
                jobApplicationService.createApplication(1L, request);

        assertSame(response, result);
        assertSame(user, application.getUser());

        verify(jobApplicationRepository).save(application);
        verify(statusHistoryRepository).save(any(ApplicationStatusHistory.class));
        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_CREATED"),
                anyString()
        );
    }

    @Test
    void createApplication_ShouldThrowException_WhenUserDoesNotExist() {
        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);

        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.createApplication(1L, request)
        );

        verifyNoInteractions(jobApplicationMapper, jobApplicationRepository);
        verifyNoInteractions(activityLogService);
    }

    @Test
    void createApplication_ShouldSetDefaultStatus_WhenStatusIsNull() {
        User user = new User();
        user.setId(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        JobApplication application = new JobApplication();

        when(request.getCompanyId()).thenReturn(null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jobApplicationMapper.toEntity(request)).thenReturn(application);
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.createApplication(1L, request);

        assertEquals("APPLIED", application.getStatus());

        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_CREATED"),
                anyString()
        );
    }

    @Test
    void createApplication_ShouldSetDefaultStatus_WhenStatusIsBlank() {
        User user = new User();
        user.setId(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        JobApplication application = new JobApplication();
        application.setStatus("   ");

        when(request.getCompanyId()).thenReturn(null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jobApplicationMapper.toEntity(request)).thenReturn(application);
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.createApplication(1L, request);

        assertEquals("APPLIED", application.getStatus());

        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_CREATED"),
                anyString()
        );
    }

    @Test
    void createApplication_ShouldThrowException_WhenCompanyDoesNotExist() {
        User user = new User();
        user.setId(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(10L);

        JobApplication application = new JobApplication();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jobApplicationMapper.toEntity(request)).thenReturn(application);
        when(companyRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.createApplication(1L, request)
        );

        verify(jobApplicationRepository, never()).save(any(JobApplication.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void getApplicationById_ShouldReturnApplication_WhenOwnedByUser() {
        JobApplication application = createOwnedApplication(1L);
        JobApplicationResponseDto response = new JobApplicationResponseDto();

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationMapper.toResponseDto(application)).thenReturn(response);

        JobApplicationResponseDto result =
                jobApplicationService.getApplicationById(10L, 1L);

        assertSame(response, result);
    }

    @Test
    void getApplicationById_ShouldThrowException_WhenApplicationDoesNotExist() {
        when(jobApplicationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.getApplicationById(99L, 1L)
        );
    }

    @Test
    void getApplicationById_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        JobApplication application = createOwnedApplication(2L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.getApplicationById(10L, 1L)
        );

        verify(jobApplicationMapper, never()).toResponseDto(any());
    }

    @Test
    void getApplicationById_ShouldThrowException_WhenApplicationIsDeleted() {
        Long applicationId = 10L;
        Long userId = 1L;

        JobApplication application = createOwnedApplication(userId);
        application.setDeletedAt(LocalDateTime.now());

        when(jobApplicationRepository.findById(applicationId))
                .thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.getApplicationById(applicationId, userId)
        );

        verify(jobApplicationMapper, never()).toResponseDto(any());
    }

    @Test
    void getAllApplications_ShouldReturnUserApplications() {
        JobApplication app1 = createOwnedApplication(1L);
        JobApplication app2 = createOwnedApplication(1L);

        when(jobApplicationRepository.findByUserIdAndDeletedAtIsNull(1L))
                .thenReturn(List.of(app1, app2));

        when(jobApplicationMapper.toResponseDto(app1))
                .thenReturn(new JobApplicationResponseDto());
        when(jobApplicationMapper.toResponseDto(app2))
                .thenReturn(new JobApplicationResponseDto());

        List<JobApplicationResponseDto> result =
                jobApplicationService.getAllApplications(1L);

        assertEquals(2, result.size());
        verify(jobApplicationRepository).findByUserIdAndDeletedAtIsNull(1L);
    }

    @Test
    void getAllApplications_ShouldReturnEmptyList_WhenNoApplicationsExist() {
        when(jobApplicationRepository.findByUserIdAndDeletedAtIsNull(1L))
                .thenReturn(List.of());

        List<JobApplicationResponseDto> result =
                jobApplicationService.getAllApplications(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verifyNoInteractions(jobApplicationMapper);
    }

    @Test
    void updateApplication_ShouldUpdateSuccessfully() {
        JobApplication application = createOwnedApplication(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(null);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        JobApplicationResponseDto result =
                jobApplicationService.updateApplication(10L, 1L, request);

        assertNotNull(result);
        verify(jobApplicationRepository).save(application);

        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_UPDATED"),
                anyString()
        );
    }

    @Test
    void updateApplication_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        JobApplication application = createOwnedApplication(2L);
        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.updateApplication(10L, 1L, request)
        );

        verify(jobApplicationRepository, never()).save(any(JobApplication.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void updateApplication_ShouldSaveStatusHistory_WhenStatusChanges() {
        JobApplication application = createOwnedApplication(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(null);
        when(request.getStatus()).thenReturn("INTERVIEW");

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.updateApplication(10L, 1L, request);

        assertEquals("INTERVIEW", application.getStatus());

        ArgumentCaptor<ApplicationStatusHistory> captor =
                ArgumentCaptor.forClass(ApplicationStatusHistory.class);

        verify(statusHistoryRepository).save(captor.capture());

        assertEquals("APPLIED", captor.getValue().getOldStatus());
        assertEquals("INTERVIEW", captor.getValue().getNewStatus());
    }

    @Test
    void updateApplication_ShouldNotSaveStatusHistory_WhenStatusDoesNotChange() {
        JobApplication application = createOwnedApplication(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(null);
        when(request.getStatus()).thenReturn("APPLIED");

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.updateApplication(10L, 1L, request);

        verifyNoInteractions(statusHistoryRepository);
    }

    @Test
    void updateApplication_ShouldThrowException_WhenCompanyDoesNotExist() {
        JobApplication application = createOwnedApplication(1L);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(99L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(companyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.updateApplication(10L, 1L, request)
        );

        verify(jobApplicationRepository, never()).save(any(JobApplication.class));
    }

    @Test
    void updateApplication_ShouldRemoveCompany_WhenCompanyIdIsNull() {
        JobApplication application = createOwnedApplication(1L);
        Company company = new Company();
        application.setCompany(company);

        JobApplicationRequestDto request = mock(JobApplicationRequestDto.class);
        when(request.getCompanyId()).thenReturn(null);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.updateApplication(10L, 1L, request);

        assertNull(application.getCompany());
    }

    @Test
    void deleteApplication_ShouldSetDeletedAt_WhenApplicationIsOwnedByUser() {
        JobApplication application = createOwnedApplication(1L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        jobApplicationService.deleteApplication(10L, 1L);

        assertNotNull(application.getDeletedAt());
        verify(jobApplicationRepository).save(application);

        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_DELETED"),
                anyString()
        );
    }

    @Test
    void deleteApplication_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        JobApplication application = createOwnedApplication(2L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.deleteApplication(10L, 1L)
        );

        verify(jobApplicationRepository, never()).save(any(JobApplication.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void deleteApplication_ShouldThrowException_WhenApplicationIsAlreadyDeleted() {
        JobApplication application = createOwnedApplication(1L);
        application.setDeletedAt(LocalDateTime.now());

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.deleteApplication(10L, 1L)
        );

        verify(jobApplicationRepository, never()).save(any(JobApplication.class));
    }

    @Test
    void updateApplicationStatus_ShouldUpdateStatusAndSaveHistory() {
        JobApplication application = createOwnedApplication(1L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationRepository.save(application)).thenReturn(application);
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        JobApplicationResponseDto result =
                jobApplicationService.updateApplicationStatus(10L, 1L, "INTERVIEW");

        assertNotNull(result);
        assertEquals("INTERVIEW", application.getStatus());

        ArgumentCaptor<ApplicationStatusHistory> captor =
                ArgumentCaptor.forClass(ApplicationStatusHistory.class);

        verify(statusHistoryRepository).save(captor.capture());

        assertEquals("APPLIED", captor.getValue().getOldStatus());
        assertEquals("INTERVIEW", captor.getValue().getNewStatus());

        verify(activityLogService).logActivity(
                eq(1L),
                eq("APPLICATION_STATUS_CHANGED"),
                anyString()
        );
    }

    @Test
    void updateApplicationStatus_ShouldNotSaveHistory_WhenStatusIsUnchanged() {
        JobApplication application = createOwnedApplication(1L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));
        when(jobApplicationMapper.toResponseDto(application))
                .thenReturn(new JobApplicationResponseDto());

        jobApplicationService.updateApplicationStatus(10L, 1L, "APPLIED");

        verify(jobApplicationRepository, never()).save(any());
        verifyNoInteractions(statusHistoryRepository);
    }

    @Test
    void updateApplicationStatus_ShouldRejectAccess_WhenApplicationBelongsToAnotherUser() {
        JobApplication application = createOwnedApplication(2L);

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.updateApplicationStatus(10L, 1L, "INTERVIEW")
        );

        verify(jobApplicationRepository, never()).save(any());
        verifyNoInteractions(statusHistoryRepository);
        verifyNoInteractions(activityLogService);
    }

    @Test
    void updateApplicationStatus_ShouldRejectAccess_WhenApplicationIsDeleted() {
        JobApplication application = createOwnedApplication(1L);
        application.setDeletedAt(LocalDateTime.now());

        when(jobApplicationRepository.findById(10L)).thenReturn(Optional.of(application));

        assertThrows(
                ResourceNotFoundException.class,
                () -> jobApplicationService.updateApplicationStatus(10L, 1L, "INTERVIEW")
        );

        verify(jobApplicationRepository, never()).save(any());
        verifyNoInteractions(statusHistoryRepository);
        verifyNoInteractions(activityLogService);
    }
}
