
package com.jobtrack.dto.response;

import java.util.List;

public class AnalyticsResponseDto {

    private Long totalApplications;
    private Long totalInterviews;
    private Long totalOffers;
    private Double offerRate;

    private List<MonthlyApplicationDto> monthlyApplications;
    private List<StatusCountDto> applicationStatuses;
    private List<StatusCountDto> interviewStatuses;

    public AnalyticsResponseDto() {
    }

    public Long getTotalApplications() {
        return totalApplications;
    }

    public void setTotalApplications(Long totalApplications) {
        this.totalApplications = totalApplications;
    }

    public Long getTotalInterviews() {
        return totalInterviews;
    }

    public void setTotalInterviews(Long totalInterviews) {
        this.totalInterviews = totalInterviews;
    }

    public Long getTotalOffers() {
        return totalOffers;
    }

    public void setTotalOffers(Long totalOffers) {
        this.totalOffers = totalOffers;
    }

    public Double getOfferRate() {
        return offerRate;
    }

    public void setOfferRate(Double offerRate) {
        this.offerRate = offerRate;
    }

    public List<MonthlyApplicationDto> getMonthlyApplications() {
        return monthlyApplications;
    }

    public void setMonthlyApplications(
            List<MonthlyApplicationDto> monthlyApplications) {
        this.monthlyApplications = monthlyApplications;
    }

    public List<StatusCountDto> getApplicationStatuses() {
        return applicationStatuses;
    }

    public void setApplicationStatuses(
            List<StatusCountDto> applicationStatuses) {
        this.applicationStatuses = applicationStatuses;
    }

    public List<StatusCountDto> getInterviewStatuses() {
        return interviewStatuses;
    }

    public void setInterviewStatuses(
            List<StatusCountDto> interviewStatuses) {
        this.interviewStatuses = interviewStatuses;
    }

    public static class MonthlyApplicationDto {

        private String month;
        private Long count;

        public MonthlyApplicationDto() {
        }

        public MonthlyApplicationDto(String month, Long count) {
            this.month = month;
            this.count = count;
        }

        public String getMonth() {
            return month;
        }

        public void setMonth(String month) {
            this.month = month;
        }

        public Long getCount() {
            return count;
        }

        public void setCount(Long count) {
            this.count = count;
        }
    }

    public static class StatusCountDto {

        private String status;
        private Long count;

        public StatusCountDto() {
        }

        public StatusCountDto(String status, Long count) {
            this.status = status;
            this.count = count;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public Long getCount() {
            return count;
        }

        public void setCount(Long count) {
            this.count = count;
        }
    }
}
