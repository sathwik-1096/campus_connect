package com.campusconnect.portal.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ClubResponse {

    private Long id;
    private String name;
    private String description;
    private String department;
    private LocalDateTime createdAt;
    private String presidentName;
    private String presidentEmail;
    private Long presidentUserId;
    private long memberCount;
    private long noticeCount;
    private long eventCount;
    private String currentUserRole;
    private boolean canManageClub;
    private boolean canPost;
    private List<ClubMemberResponse> coreMembers = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPresidentName() {
        return presidentName;
    }

    public void setPresidentName(String presidentName) {
        this.presidentName = presidentName;
    }

    public String getPresidentEmail() {
        return presidentEmail;
    }

    public void setPresidentEmail(String presidentEmail) {
        this.presidentEmail = presidentEmail;
    }

    public Long getPresidentUserId() {
        return presidentUserId;
    }

    public void setPresidentUserId(Long presidentUserId) {
        this.presidentUserId = presidentUserId;
    }

    public long getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(long memberCount) {
        this.memberCount = memberCount;
    }

    public long getNoticeCount() {
        return noticeCount;
    }

    public void setNoticeCount(long noticeCount) {
        this.noticeCount = noticeCount;
    }

    public long getEventCount() {
        return eventCount;
    }

    public void setEventCount(long eventCount) {
        this.eventCount = eventCount;
    }

    public String getCurrentUserRole() {
        return currentUserRole;
    }

    public void setCurrentUserRole(String currentUserRole) {
        this.currentUserRole = currentUserRole;
    }

    public boolean isCanManageClub() {
        return canManageClub;
    }

    public void setCanManageClub(boolean canManageClub) {
        this.canManageClub = canManageClub;
    }

    public boolean isCanPost() {
        return canPost;
    }

    public void setCanPost(boolean canPost) {
        this.canPost = canPost;
    }

    public List<ClubMemberResponse> getCoreMembers() {
        return coreMembers;
    }

    public void setCoreMembers(List<ClubMemberResponse> coreMembers) {
        this.coreMembers = coreMembers;
    }
}
