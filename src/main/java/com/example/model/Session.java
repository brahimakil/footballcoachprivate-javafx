package com.example.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Session {
    private int sessionId;
    private int coachId;
    private int clientId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private BigDecimal sessionPrice;
    private SessionStatus status;
    private boolean billable;
    private String notes;
    private int createdBy;
    private LocalDateTime createdAt;
    private Integer seriesId;

    // Additional fields for display purposes
    private String coachName;
    private String clientName;
    private String createdByName;

    // Constructors
    public Session() {}

    public Session(int coachId, int clientId, LocalDateTime startAt, LocalDateTime endAt, 
                  BigDecimal sessionPrice, int createdBy) {
        this.coachId = coachId;
        this.clientId = clientId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.sessionPrice = sessionPrice;
        this.status = SessionStatus.SCHEDULED;
        this.billable = true;
        this.createdBy = createdBy;
    }

    // Getters and Setters
    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }

    public int getCoachId() { return coachId; }
    public void setCoachId(int coachId) { this.coachId = coachId; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }

    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }

    public BigDecimal getSessionPrice() { return sessionPrice; }
    public void setSessionPrice(BigDecimal sessionPrice) { this.sessionPrice = sessionPrice; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    public boolean isBillable() { return billable; }
    public void setBillable(boolean billable) { this.billable = billable; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getCreatedBy() { return createdBy; }
    public void setCreatedBy(int createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getSeriesId() { return seriesId; }
    public void setSeriesId(Integer seriesId) { this.seriesId = seriesId; }

    // Display fields
    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
}