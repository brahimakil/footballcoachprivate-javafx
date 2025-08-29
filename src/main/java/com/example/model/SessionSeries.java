package com.example.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public class SessionSeries {
    private int seriesId;
    private int coachId;
    private int clientId;
    private LocalDate startDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int dayOfWeek; // 1=Monday, 7=Sunday
    private int repeatEveryWeeks;
    private int occurrences;
    private BigDecimal sessionPrice;
    private boolean active;
    private int createdBy;
    private LocalDateTime createdAt;

    // Display fields
    private String coachName;
    private String clientName;
    private String createdByName;

    // Constructors
    public SessionSeries() {}

    public SessionSeries(int coachId, int clientId, LocalDate startDate, LocalTime startTime, 
                        LocalTime endTime, int dayOfWeek, int occurrences, BigDecimal sessionPrice, int createdBy) {
        this.coachId = coachId;
        this.clientId = clientId;
        this.startDate = startDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.dayOfWeek = dayOfWeek;
        this.repeatEveryWeeks = 1;
        this.occurrences = occurrences;
        this.sessionPrice = sessionPrice;
        this.active = true;
        this.createdBy = createdBy;
    }

    // Getters and Setters
    public int getSeriesId() { return seriesId; }
    public void setSeriesId(int seriesId) { this.seriesId = seriesId; }

    public int getCoachId() { return coachId; }
    public void setCoachId(int coachId) { this.coachId = coachId; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public int getRepeatEveryWeeks() { return repeatEveryWeeks; }
    public void setRepeatEveryWeeks(int repeatEveryWeeks) { this.repeatEveryWeeks = repeatEveryWeeks; }

    public int getOccurrences() { return occurrences; }
    public void setOccurrences(int occurrences) { this.occurrences = occurrences; }

    public BigDecimal getSessionPrice() { return sessionPrice; }
    public void setSessionPrice(BigDecimal sessionPrice) { this.sessionPrice = sessionPrice; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getCreatedBy() { return createdBy; }
    public void setCreatedBy(int createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Display fields
    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public String getDayOfWeekName() {
        String[] days = {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        return days[dayOfWeek];
    }
}