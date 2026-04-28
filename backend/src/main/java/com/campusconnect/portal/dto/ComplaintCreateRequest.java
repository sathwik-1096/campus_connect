package com.campusconnect.portal.dto;

import com.campusconnect.portal.model.ComplaintVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ComplaintCreateRequest {

    @NotNull
    private Long createdByUserId;

    @NotBlank
    private String category;

    @NotBlank
    private String exactLocation;

    @NotBlank
    private String description;

    @NotNull
    private ComplaintVisibility visibility;

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getExactLocation() {
        return exactLocation;
    }

    public void setExactLocation(String exactLocation) {
        this.exactLocation = exactLocation;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ComplaintVisibility getVisibility() {
        return visibility;
    }

    public void setVisibility(ComplaintVisibility visibility) {
        this.visibility = visibility;
    }
}
