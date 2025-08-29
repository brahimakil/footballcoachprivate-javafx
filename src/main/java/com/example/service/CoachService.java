package com.example.service;

import com.example.dao.CoachDAO;
import com.example.model.Coach;
import java.sql.SQLException;
import java.util.List;

public class CoachService {
    private CoachDAO coachDAO;

    public CoachService() {
        this.coachDAO = new CoachDAO();
    }

    public List<Coach> getAllCoaches() throws SQLException {
        return coachDAO.findAll();
    }

    public Coach getCoachById(int id) throws SQLException {
        return coachDAO.findById(id);
    }

    public Coach saveCoach(Coach coach) throws SQLException {
        // Validate email uniqueness
        if (coach.getEmail() != null && !coach.getEmail().trim().isEmpty()) {
            if (coachDAO.emailExists(coach.getEmail(), coach.getCoachId() > 0 ? coach.getCoachId() : null)) {
                throw new IllegalArgumentException("Email already exists");
            }
        }

        if (coach.getCoachId() > 0) {
            return coachDAO.update(coach);
        } else {
            return coachDAO.save(coach);
        }
    }

    public boolean deleteCoach(int id) throws SQLException {
        return coachDAO.delete(id);
    }

    public List<Coach> searchCoachesByName(String name) throws SQLException {
        return coachDAO.findByName(name);
    }

    public boolean validateCoach(Coach coach) {
        if (coach.getCoachName() == null || coach.getCoachName().trim().isEmpty()) {
            return false;
        }
        if (coach.getEmail() != null && !coach.getEmail().trim().isEmpty()) {
            return coach.getEmail().matches("^[A-Za-z0-9+_.-]+@(.+)$");
        }
        return true;
    }
}
