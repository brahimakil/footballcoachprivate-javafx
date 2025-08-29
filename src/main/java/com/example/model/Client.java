package com.example.model;

import java.time.LocalDateTime;

public class Client {
    private int clientId;
    private String clientName;
    private Integer clientAge;
    private Gender clientGender;
    private String phone;
    private String email;
    private LocalDateTime createdAt;
    
    // Login credentials
    private String username;
    private String passwordHash;
    private boolean canLogin;

    // Constructors
    public Client() {}

    public Client(String clientName, Integer clientAge, Gender clientGender, String phone, String email) {
        this.clientName = clientName;
        this.clientAge = clientAge;
        this.clientGender = clientGender;
        this.phone = phone;
        this.email = email;
        this.canLogin = false; // Default to false
    }

    // Getters and Setters
    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public Integer getClientAge() { return clientAge; }
    public void setClientAge(Integer clientAge) { this.clientAge = clientAge; }

    public Gender getClientGender() { return clientGender; }
    public void setClientGender(Gender clientGender) { this.clientGender = clientGender; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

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
        return clientName;
    }
}

