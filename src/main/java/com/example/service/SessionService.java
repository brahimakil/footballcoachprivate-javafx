package com.example.service;

import com.example.dao.SessionDAO;
import com.example.model.Session;
import com.example.util.SessionManager;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class SessionService {
    private SessionDAO sessionDAO;

    public SessionService() {
        this.sessionDAO = new SessionDAO();
    }

    public List<Session> getAllSessions() throws SQLException {
        return sessionDAO.findAll();
    }

    public Session getSessionById(int id) throws SQLException {
        return sessionDAO.findById(id);
    }

    public Session saveSession(Session session) throws SQLException {
        // Validate time conflict
        if (sessionDAO.hasConflict(session.getCoachId(), session.getStartAt(), session.getEndAt(), 
                                 session.getSessionId() > 0 ? session.getSessionId() : null)) {
            throw new IllegalArgumentException("Coach has a conflicting session at this time");
        }

        // Set created by if new session
        if (session.getSessionId() == 0) {
            session.setCreatedBy(SessionManager.getInstance().getCurrentAdmin().getAdminId());
        }

        if (session.getSessionId() > 0) {
            return sessionDAO.update(session);
        } else {
            return sessionDAO.save(session);
        }
    }

    public boolean deleteSession(int id) throws SQLException {
        return sessionDAO.delete(id);
    }

    public List<Session> getSessionsByCoach(int coachId, LocalDateTime startDate, LocalDateTime endDate) throws SQLException {
        return sessionDAO.findByCoach(coachId, startDate, endDate);
    }

    public List<Session> getSessionsByClient(int clientId, LocalDateTime startDate, LocalDateTime endDate) throws SQLException {
        return sessionDAO.findByClient(clientId, startDate, endDate);
    }

    public boolean validateSession(Session session) {
        if (session.getStartAt() == null || session.getEndAt() == null) {
            return false;
        }
        if (session.getStartAt().isAfter(session.getEndAt())) {
            return false;
        }
        if (session.getSessionPrice() == null || session.getSessionPrice().doubleValue() < 0) {
            return false;
        }
        return true;
    }
}
