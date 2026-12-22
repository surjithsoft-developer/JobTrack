
package com.jobtrack.dto.response;

public class DashboardSummaryResponseDto {

    private Long totalApplications;
    private Long appliedCount;
    private Long interviewCount;
    private Long offerCount;
    private Long rejectedCount;
    private Long upcomingInterviews;
    private Long pendingReminders;

    public DashboardSummaryResponseDto() {
    }

    public Long getTotalApplications() {
        return totalApplications;
    }

    public void setTotalApplications(Long totalApplications) {
        this.totalApplications = totalApplications;
    }

    public Long getAppliedCount() {
        return appliedCount;
    }

    public void setAppliedCount(Long appliedCount) {
        this.appliedCount = appliedCount;
    }

    public Long getInterviewCount() {
        return interviewCount;
    }

    public void setInterviewCount(Long interviewCount) {
        this.interviewCount = interviewCount;
    }

    public Long getOfferCount() {
        return offerCount;
    }

    public void setOfferCount(Long offerCount) {
        this.offerCount = offerCount;
    }

    public Long getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(Long rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public Long getUpcomingInterviews() {
        return upcomingInterviews;
    }

    public void setUpcomingInterviews(Long upcomingInterviews) {
        this.upcomingInterviews = upcomingInterviews;
    }

    public Long getPendingReminders() {
        return pendingReminders;
    }

    public void setPendingReminders(Long pendingReminders) {
        this.pendingReminders = pendingReminders;
    }
}
