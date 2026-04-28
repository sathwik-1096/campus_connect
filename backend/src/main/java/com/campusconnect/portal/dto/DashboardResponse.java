package com.campusconnect.portal.dto;

import java.util.ArrayList;
import java.util.List;

public class DashboardResponse {

    private long totalComplaints;
    private long pendingComplaints;
    private long resolvedComplaints;
    private long escalatedComplaints;
    private long activeUsers;
    private long activityLogs;
    private long mostLikedCount;
    private long helpdeskQueries;
    private List<ComplaintResponse> recentComplaints = new ArrayList<>();
    private List<NoticeResponse> recentNotices = new ArrayList<>();

    public long getTotalComplaints() {
        return totalComplaints;
    }

    public void setTotalComplaints(long totalComplaints) {
        this.totalComplaints = totalComplaints;
    }

    public long getPendingComplaints() {
        return pendingComplaints;
    }

    public void setPendingComplaints(long pendingComplaints) {
        this.pendingComplaints = pendingComplaints;
    }

    public long getResolvedComplaints() {
        return resolvedComplaints;
    }

    public void setResolvedComplaints(long resolvedComplaints) {
        this.resolvedComplaints = resolvedComplaints;
    }

    public long getEscalatedComplaints() {
        return escalatedComplaints;
    }

    public void setEscalatedComplaints(long escalatedComplaints) {
        this.escalatedComplaints = escalatedComplaints;
    }

    public long getActiveUsers() {
        return activeUsers;
    }

    public void setActiveUsers(long activeUsers) {
        this.activeUsers = activeUsers;
    }

    public long getActivityLogs() {
        return activityLogs;
    }

    public void setActivityLogs(long activityLogs) {
        this.activityLogs = activityLogs;
    }

    public long getMostLikedCount() {
        return mostLikedCount;
    }

    public void setMostLikedCount(long mostLikedCount) {
        this.mostLikedCount = mostLikedCount;
    }

    public long getHelpdeskQueries() {
        return helpdeskQueries;
    }

    public void setHelpdeskQueries(long helpdeskQueries) {
        this.helpdeskQueries = helpdeskQueries;
    }

    public List<ComplaintResponse> getRecentComplaints() {
        return recentComplaints;
    }

    public void setRecentComplaints(List<ComplaintResponse> recentComplaints) {
        this.recentComplaints = recentComplaints;
    }

    public List<NoticeResponse> getRecentNotices() {
        return recentNotices;
    }

    public void setRecentNotices(List<NoticeResponse> recentNotices) {
        this.recentNotices = recentNotices;
    }
}
