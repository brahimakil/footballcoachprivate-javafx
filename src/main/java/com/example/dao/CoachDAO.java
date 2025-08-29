package com.example.dao;

import com.example.model.Coach;
import com.example.model.Gender;
import com.example.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CoachDAO implements BaseDAO<Coach, Integer> {

    @Override
    public Coach save(Coach coach) throws SQLException {
        String sql = "INSERT INTO coaches (coach_name, coach_age, coach_gender, phone, email, specialty, username, password_hash, can_login) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, coach.getCoachName());
            stmt.setObject(2, coach.getCoachAge());
            stmt.setString(3, coach.getCoachGender() != null ? coach.getCoachGender().getDisplayName() : null);
            stmt.setString(4, coach.getPhone());
            stmt.setString(5, coach.getEmail());
            stmt.setString(6, coach.getSpecialty());
            stmt.setString(7, coach.getUsername());
            stmt.setString(8, coach.getPasswordHash());
            stmt.setBoolean(9, coach.isCanLogin());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating coach failed, no rows affected.");
            }
            
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    coach.setCoachId(generatedKeys.getInt(1));
                } else {
                    throw new SQLException("Creating coach failed, no ID obtained.");
                }
            }
        }
        return coach;
    }

    @Override
    public Coach findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM coaches WHERE coach_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToCoach(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Coach> findAll() throws SQLException {
        List<Coach> coaches = new ArrayList<>();
        String sql = "SELECT * FROM coaches ORDER BY coach_name";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                coaches.add(mapResultSetToCoach(rs));
            }
        }
        return coaches;
    }

    @Override
    public Coach update(Coach coach) throws SQLException {
        String sql = "UPDATE coaches SET coach_name = ?, coach_age = ?, coach_gender = ?, phone = ?, email = ?, specialty = ? WHERE coach_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, coach.getCoachName());
            stmt.setObject(2, coach.getCoachAge());
            stmt.setString(3, coach.getCoachGender() != null ? coach.getCoachGender().getDisplayName() : null);
            stmt.setString(4, coach.getPhone());
            stmt.setString(5, coach.getEmail());
            stmt.setString(6, coach.getSpecialty());
            stmt.setInt(7, coach.getCoachId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating coach failed, no rows affected.");
            }
        }
        return coach;
    }

    @Override
    public boolean delete(Integer id) throws SQLException {
        String sql = "DELETE FROM coaches WHERE coach_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<Coach> findByName(String name) throws SQLException {
        List<Coach> coaches = new ArrayList<>();
        String sql = "SELECT * FROM coaches WHERE coach_name LIKE ? ORDER BY coach_name";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, "%" + name + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    coaches.add(mapResultSetToCoach(rs));
                }
            }
        }
        return coaches;
    }

    public boolean emailExists(String email, Integer excludeId) throws SQLException {
        String sql = excludeId != null ? 
            "SELECT COUNT(*) FROM coaches WHERE email = ? AND coach_id != ?" :
            "SELECT COUNT(*) FROM coaches WHERE email = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            if (excludeId != null) {
                stmt.setInt(2, excludeId);
            }
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    public Coach updateLoginCredentials(Coach coach) throws SQLException {
        String sql = "UPDATE coaches SET username = ?, password_hash = ?, can_login = ? WHERE coach_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, coach.getUsername());
            stmt.setString(2, coach.getPasswordHash());
            stmt.setBoolean(3, coach.isCanLogin());
            stmt.setInt(4, coach.getCoachId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating coach login credentials failed, no rows affected.");
            }
        }
        return coach;
    }

    public Coach findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM coaches WHERE username = ? AND can_login = true";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToCoach(rs);
                }
            }
        }
        return null;
    }

    public boolean usernameExists(String username, Integer excludeId) throws SQLException {
        String sql = excludeId != null ? 
            "SELECT COUNT(*) FROM coaches WHERE username = ? AND coach_id != ?" :
            "SELECT COUNT(*) FROM coaches WHERE username = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            if (excludeId != null) {
                stmt.setInt(2, excludeId);
            }
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    private Coach mapResultSetToCoach(ResultSet rs) throws SQLException {
        Coach coach = new Coach();
        coach.setCoachId(rs.getInt("coach_id"));
        coach.setCoachName(rs.getString("coach_name"));
        
        Integer age = rs.getObject("coach_age", Integer.class);
        coach.setCoachAge(age);
        
        String genderStr = rs.getString("coach_gender");
        if (genderStr != null) {
            coach.setCoachGender(Gender.fromString(genderStr));
        }
        
        coach.setPhone(rs.getString("phone"));
        coach.setEmail(rs.getString("email"));
        coach.setSpecialty(rs.getString("specialty"));
        
        // Login credentials
        coach.setUsername(rs.getString("username"));
        coach.setPasswordHash(rs.getString("password_hash"));
        coach.setCanLogin(rs.getBoolean("can_login"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            coach.setCreatedAt(timestamp.toLocalDateTime());
        }
        
        return coach;
    }
}
