package com.campusconnect.portal.dto;

import com.campusconnect.portal.model.HelpdeskStatus;

import java.time.LocalDateTime;

public class HelpdeskResponse {

    private Long id;
    private String question;
    private HelpdeskStatus status;
    private String requesterName;
    private String requesterRole;
    private LocalDateTime createdAt;
    private String answerText;
    private String answeredByName;
    private String answeredByRole;
    private LocalDateTime answeredAt;
    private boolean canDeleteAnswer;
    private boolean canDeleteTicket;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public HelpdeskStatus getStatus() {
        return status;
    }

    public void setStatus(HelpdeskStatus status) {
        this.status = status;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
    }

    public String getRequesterRole() {
        return requesterRole;
    }

    public void setRequesterRole(String requesterRole) {
        this.requesterRole = requesterRole;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getAnswerText() {
        return answerText;
    }

    public void setAnswerText(String answerText) {
        this.answerText = answerText;
    }

    public String getAnsweredByName() {
        return answeredByName;
    }

    public void setAnsweredByName(String answeredByName) {
        this.answeredByName = answeredByName;
    }

    public String getAnsweredByRole() {
        return answeredByRole;
    }

    public void setAnsweredByRole(String answeredByRole) {
        this.answeredByRole = answeredByRole;
    }

    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }

    public void setAnsweredAt(LocalDateTime answeredAt) {
        this.answeredAt = answeredAt;
    }

    public boolean isCanDeleteAnswer() {
        return canDeleteAnswer;
    }

    public void setCanDeleteAnswer(boolean canDeleteAnswer) {
        this.canDeleteAnswer = canDeleteAnswer;
    }

    public boolean isCanDeleteTicket() {
        return canDeleteTicket;
    }

    public void setCanDeleteTicket(boolean canDeleteTicket) {
        this.canDeleteTicket = canDeleteTicket;
    }
}
