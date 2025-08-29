package com.example.service;

import com.example.dao.AdminDAO;
import com.example.dao.CoachDAO;
import com.example.dao.ClientDAO;
import com.example.model.Admin;
import com.example.model.Coach;
import com.example.model.Client;
import com.example.model.UserType;
import com.example.util.PasswordUtil;
import com.example.util.SessionManager;
import java.sql.SQLException;

public class AuthService {
    private AdminDAO adminDAO;
    private CoachDAO coachDAO;
    private ClientDAO clientDAO;

    public AuthService() {
        this.adminDAO = new AdminDAO();
        this.coachDAO = new CoachDAO();
        this.clientDAO = new ClientDAO();
    }

    public boolean login(String username, String password, UserType userType) {
        try {
            switch (userType) {
                case ADMIN:
                    return loginAdmin(username, password);
                case COACH:
                    return loginCoach(username, password);
                case CLIENT:
                    return loginClient(username, password);
                default:
                    return false;
            }
        } catch (SQLException e) {
            System.err.println("Login error: " + e.getMessage());
            return false;
        }
    }

    private boolean loginAdmin(String username, String password) throws SQLException {
        Admin admin = adminDAO.findByUsername(username);
        if (admin != null && PasswordUtil.verifyPassword(password, admin.getPasswordHash())) {
            SessionManager.getInstance().setCurrentAdmin(admin);
            return true;
        }
        return false;
    }

    private boolean loginCoach(String username, String password) throws SQLException {
        Coach coach = coachDAO.findByUsername(username);
        if (coach != null && coach.isCanLogin() && 
            PasswordUtil.verifyPassword(password, coach.getPasswordHash())) {
            SessionManager.getInstance().setCurrentCoach(coach);
            return true;
        }
        return false;
    }

    private boolean loginClient(String username, String password) throws SQLException {
        Client client = clientDAO.findByUsername(username);
        if (client != null && client.isCanLogin() && 
            PasswordUtil.verifyPassword(password, client.getPasswordHash())) {
            SessionManager.getInstance().setCurrentClient(client);
            return true;
        }
        return false;
    }

    public void logout() {
        SessionManager.getInstance().logout();
    }

    public boolean isLoggedIn() {
        return SessionManager.getInstance().isLoggedIn();
    }

    public UserType getCurrentUserType() {
        return SessionManager.getInstance().getCurrentUserType();
    }

    public String getCurrentUserName() {
        return SessionManager.getInstance().getCurrentUserName();
    }

    // Admin registration (existing method)
    public boolean registerAdmin(String username, String password, String fullName) {
        try {
            if (adminDAO.usernameExists(username)) {
                return false;
            }
            String hashedPassword = PasswordUtil.hashPassword(password);
            Admin admin = new Admin(username, hashedPassword, fullName);
            adminDAO.save(admin);
            return true;
        } catch (SQLException e) {
            System.err.println("Registration error: " + e.getMessage());
            return false;
        }
    }

    // Coach login credentials management
    public boolean setupCoachLogin(int coachId, String username, String password) {
        try {
            if (coachDAO.usernameExists(username, coachId)) {
                return false;
            }
            Coach coach = coachDAO.findById(coachId);
            if (coach != null) {
                coach.setUsername(username);
                coach.setPasswordHash(PasswordUtil.hashPassword(password));
                coach.setCanLogin(true);
                coachDAO.updateLoginCredentials(coach);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Coach login setup error: " + e.getMessage());
        }
        return false;
    }

    // Client login credentials management
    public boolean setupClientLogin(int clientId, String username, String password) {
        try {
            if (clientDAO.usernameExists(username, clientId)) {
                return false;
            }
            Client client = clientDAO.findById(clientId);
            if (client != null) {
                client.setUsername(username);
                client.setPasswordHash(PasswordUtil.hashPassword(password));
                client.setCanLogin(true);
                clientDAO.updateLoginCredentials(client);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Client login setup error: " + e.getMessage());
        }
        return false;
    }
}

