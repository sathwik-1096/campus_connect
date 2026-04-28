package com.campusconnect.portal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ClubCreateRequest {

    @NotNull
    private Long actorUserId;

    @NotNull
    private Long hodUserId;

    @NotBlank
    private String name;

    @NotBlank
    private String description;

    private String department;

    private String presidentEmail;
    private String presidentCollegeId;
    private Long presidentUserId;

    public Long getActorUserId() {
        return actorUserId;
    }

    public void setActorUserId(Long actorUserId) {
        this.actorUserId = actorUserId;
    }

    public Long getHodUserId() {
        return hodUserId;
    }

    public void setHodUserId(Long hodUserId) {
        this.hodUserId = hodUserId;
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

    public String getPresidentEmail() {
        return presidentEmail;
    }

    public void setPresidentEmail(String presidentEmail) {
        this.presidentEmail = presidentEmail;
    }

    public String getPresidentCollegeId() {
        return presidentCollegeId;
    }

    public void setPresidentCollegeId(String presidentCollegeId) {
        this.presidentCollegeId = presidentCollegeId;
    }

    public Long getPresidentUserId() {
        return presidentUserId;
    }

    public void setPresidentUserId(Long presidentUserId) {
        this.presidentUserId = presidentUserId;
    }
}
