package com.example.service;

import com.example.dao.SessionDAO;
import com.example.model.Session;
import com.example.model.SessionStatus;
import javafx.application.Platform;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SessionStatusService {
    private static SessionStatusService instance;
    private SessionDAO sessionDAO;
    private ScheduledExecutorService scheduler;

    private SessionStatusService() {
        this.sessionDAO = new SessionDAO();
        this.scheduler = Executors.newScheduledThreadPool(1);
        startAutoStatusUpdate();
    }

    public static SessionStatusService getInstance() {
        if (instance == null) {
            instance = new SessionStatusService();
        }
        return instance;
    }

    private void startAutoStatusUpdate() {
        // Run every 1 minute to check for completed sessions
        scheduler.scheduleAtFixedRate(this::updateCompletedSessions, 0, 1, TimeUnit.MINUTES);
    }

    private void updateCompletedSessions() {
        try {
            List<Session> allSessions = sessionDAO.findAll();
            LocalDateTime now = LocalDateTime.now();

            for (Session session : allSessions) {
                // If session is scheduled and end time has passed, mark as completed
                if (session.getStatus() == SessionStatus.SCHEDULED && 
                    session.getEndAt() != null && 
                    session.getEndAt().isBefore(now)) {
                    
                    session.setStatus(SessionStatus.COMPLETED);
                    sessionDAO.update(session);
                    
                    System.out.println("Auto-completed session: " + session.getSessionId() + 
                                     " for coach: " + session.getCoachName() + 
                                     " and client: " + session.getClientName());
                }
            }
        } catch (SQLException e) {
            System.err.println("Error updating session statuses: " + e.getMessage());
        }
    }

    public void shutdown() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
        }
    }
}

