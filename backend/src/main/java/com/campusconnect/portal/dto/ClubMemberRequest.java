package com.campusconnect.portal.dto;

import jakarta.validation.constraints.NotNull;

public class ClubMemberRequest {

    @NotNull
    private Long actorUserId;

    private String memberEmail;
    private String memberCollegeId;
    private Long memberUserId;

    public Long getActorUserId() {
        return actorUserId;
    }

    public void setActorUserId(Long actorUserId) {
        this.actorUserId = actorUserId;
    }

    public String getMemberEmail() {
        return memberEmail;
    }

    public void setMemberEmail(String memberEmail) {
        this.memberEmail = memberEmail;
    }

    public String getMemberCollegeId() {
        return memberCollegeId;
    }

    public void setMemberCollegeId(String memberCollegeId) {
        this.memberCollegeId = memberCollegeId;
    }

    public Long getMemberUserId() {
        return memberUserId;
    }

    public void setMemberUserId(Long memberUserId) {
        this.memberUserId = memberUserId;
    }
}
