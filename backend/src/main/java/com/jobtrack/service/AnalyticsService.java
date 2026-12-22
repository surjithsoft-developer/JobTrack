
package com.jobtrack.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jobtrack.dto.response.AnalyticsResponseDto;
import com.jobtrack.dto.response.AnalyticsResponseDto.MonthlyApplicationDto;
import com.jobtrack.dto.response.AnalyticsResponseDto.StatusCountDto;
import com.jobtrack.entity.Interview;
import com.jobtrack.entity.JobApplication;
import com.jobtrack.repository.InterviewRepository;
import com.jobtrack.repository.JobApplicationRepository;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewRepository interviewRepository;

    private static final DateTimeFormatter MONTH_FORMATTER =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    public AnalyticsService(
            JobApplicationRepository jobApplicationRepository,
            InterviewRepository interviewRepository) {

        this.jobApplicationRepository = jobApplicationRepository;
        this.interviewRepository = interviewRepository;
    }

    public AnalyticsResponseDto getAnalytics(Long userId) {

        long totalApplications =
                jobApplicationRepository.countByUserIdAndDeletedAtIsNull(userId);

        long totalOffers =
                jobApplicationRepository.countByUserIdAndStatusAndDeletedAtIsNull(
                        userId, "OFFER"
                );

        List<JobApplication> applications =
                jobApplicationRepository.findByUserIdAndDeletedAtIsNull(userId);

        List<Interview> scheduledInterviews =
                interviewRepository
                        .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                                userId, "SCHEDULED"
                        );

        List<Interview> completedInterviews =
                interviewRepository
                        .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                                userId, "COMPLETED"
                        );

        List<Interview> cancelledInterviews =
                interviewRepository
                        .findByApplication_User_IdAndApplication_DeletedAtIsNullAndStatus(
                                userId, "CANCELLED"
                        );

        long totalInterviews = scheduledInterviews.size()
                + completedInterviews.size()
                + cancelledInterviews.size();

        double offerRate = totalApplications == 0
                ? 0.0
                : Math.round((totalOffers * 1000.0) / totalApplications) / 10.0;

        AnalyticsResponseDto response = new AnalyticsResponseDto();

        response.setTotalApplications(totalApplications);
        response.setTotalInterviews(totalInterviews);
        response.setTotalOffers(totalOffers);
        response.setOfferRate(offerRate);

        response.setMonthlyApplications(
                buildMonthlyApplications(applications)
        );

        response.setApplicationStatuses(
                buildApplicationStatuses(userId)
        );

        response.setInterviewStatuses(
                buildInterviewStatuses(
                        scheduledInterviews,
                        completedInterviews,
                        cancelledInterviews
                )
        );

        return response;
    }

    private List<MonthlyApplicationDto> buildMonthlyApplications(
            List<JobApplication> applications) {

        YearMonth currentMonth = YearMonth.now();
        YearMonth startMonth = currentMonth.minusMonths(11);

        Map<YearMonth, Long> monthlyCounts = new LinkedHashMap<>();

        for (int i = 0; i < 12; i++) {
            monthlyCounts.put(startMonth.plusMonths(i), 0L);
        }

        for (JobApplication application : applications) {

            LocalDate applicationDate = application.getAppliedAt();

            if (applicationDate == null && application.getCreatedAt() != null) {
                applicationDate = application.getCreatedAt().toLocalDate();
            }

            if (applicationDate == null) {
                continue;
            }

            YearMonth applicationMonth = YearMonth.from(applicationDate);

            if (monthlyCounts.containsKey(applicationMonth)) {
                monthlyCounts.merge(applicationMonth, 1L, Long::sum);
            }
        }

        List<MonthlyApplicationDto> result = new ArrayList<>();

        monthlyCounts.forEach((month, count) ->
                result.add(
                        new MonthlyApplicationDto(
                                month.format(MONTH_FORMATTER),
                                count
                        )
                )
        );

        return result;
    }

    private List<StatusCountDto> buildApplicationStatuses(Long userId) {

        List<StatusCountDto> statuses = new ArrayList<>();

        statuses.add(new StatusCountDto(
                "Applied",
                jobApplicationRepository
                        .countByUserIdAndStatusAndDeletedAtIsNull(userId, "APPLIED")
        ));

        statuses.add(new StatusCountDto(
                "Interview",
                jobApplicationRepository
                        .countByUserIdAndStatusAndDeletedAtIsNull(userId, "INTERVIEW")
        ));

        statuses.add(new StatusCountDto(
                "Offer",
                jobApplicationRepository
                        .countByUserIdAndStatusAndDeletedAtIsNull(userId, "OFFER")
        ));

        statuses.add(new StatusCountDto(
                "Rejected",
                jobApplicationRepository
                        .countByUserIdAndStatusAndDeletedAtIsNull(userId, "REJECTED")
        ));

        return statuses;
    }

    private List<StatusCountDto> buildInterviewStatuses(
            List<Interview> scheduled,
            List<Interview> completed,
            List<Interview> cancelled) {

        List<StatusCountDto> statuses = new ArrayList<>();

        statuses.add(new StatusCountDto("Scheduled", (long) scheduled.size()));
        statuses.add(new StatusCountDto("Completed", (long) completed.size()));
        statuses.add(new StatusCountDto("Cancelled", (long) cancelled.size()));

        return statuses;
    }
}
