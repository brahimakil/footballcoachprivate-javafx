package com.example.util;

import com.example.model.Admin;
import com.example.model.Coach;
import com.example.model.Client;
import com.example.model.UserType;

public class SessionManager {
    private static SessionManager instance;
    private Admin currentAdmin;
    private Coach currentCoach;
    private Client currentClient;
    private UserType currentUserType;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public void setCurrentAdmin(Admin admin) {
        clearSession();
        this.currentAdmin = admin;
        this.currentUserType = UserType.ADMIN;
    }

    public void setCurrentCoach(Coach coach) {
        clearSession();
        this.currentCoach = coach;
        this.currentUserType = UserType.COACH;
    }

    public void setCurrentClient(Client client) {
        clearSession();
        this.currentClient = client;
        this.currentUserType = UserType.CLIENT;
    }

    public Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public Coach getCurrentCoach() {
        return currentCoach;
    }

    public Client getCurrentClient() {
        return currentClient;
    }

    public UserType getCurrentUserType() {
        return currentUserType;
    }

    public boolean isLoggedIn() {
        return currentUserType != null;
    }

    public String getCurrentUserName() {
        switch (currentUserType) {
            case ADMIN:
                return currentAdmin != null ? currentAdmin.getFullName() : "Unknown Admin";
            case COACH:
                return currentCoach != null ? currentCoach.getCoachName() : "Unknown Coach";
            case CLIENT:
                return currentClient != null ? currentClient.getClientName() : "Unknown Client";
            default:
                return "Unknown User";
        }
    }

    public void logout() {
        clearSession();
    }

    private void clearSession() {
        this.currentAdmin = null;
        this.currentCoach = null;
        this.currentClient = null;
        this.currentUserType = null;
    }
}
