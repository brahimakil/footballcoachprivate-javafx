package com.example.model;

import java.time.LocalDateTime;

public class Coach {
    private int coachId;
    private String coachName;
    private Integer coachAge;
    private Gender coachGender;
    private String phone;
    private String email;
    private String specialty;
    private LocalDateTime createdAt;
    
    // Login credentials
    private String username;
    private String passwordHash;
    private boolean canLogin;

    // Constructors
    public Coach() {}

    public Coach(String coachName, Integer coachAge, Gender coachGender, String phone, String email, String specialty) {
        this.coachName = coachName;
        this.coachAge = coachAge;
        this.coachGender = coachGender;
        this.phone = phone;
        this.email = email;
        this.specialty = specialty;
        this.canLogin = false; // Default to false
    }

    // Getters and Setters
    public int getCoachId() { return coachId; }
    public void setCoachId(int coachId) { this.coachId = coachId; }

    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }

    public Integer getCoachAge() { return coachAge; }
    public void setCoachAge(Integer coachAge) { this.coachAge = coachAge; }

    public Gender getCoachGender() { return coachGender; }
    public void setCoachGender(Gender coachGender) { this.coachGender = coachGender; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Login credentials
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public boolean isCanLogin() { return canLogin; }
    public void setCanLogin(boolean canLogin) { this.canLogin = canLogin; }

    @Override
    public String toString() {
        return coachName;
    }
}

