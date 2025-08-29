package com.example.dao;

import com.example.model.Session;
import com.example.model.SessionStatus;
import com.example.util.DatabaseConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SessionDAO implements BaseDAO<Session, Integer> {

    @Override
    public Session save(Session session) throws SQLException {
        String sql = "INSERT INTO sessions (coach_id, client_id, start_at, end_at, session_price, status, billable, notes, created_by, series_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, session.getCoachId());
            stmt.setInt(2, session.getClientId());
            stmt.setTimestamp(3, Timestamp.valueOf(session.getStartAt()));
            stmt.setTimestamp(4, Timestamp.valueOf(session.getEndAt()));
            stmt.setBigDecimal(5, session.getSessionPrice());
            stmt.setString(6, session.getStatus().getValue());
            stmt.setBoolean(7, session.isBillable());
            stmt.setString(8, session.getNotes());
            stmt.setInt(9, session.getCreatedBy());
            stmt.setObject(10, session.getSeriesId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating session failed, no rows affected.");
            }
            
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    session.setSessionId(generatedKeys.getInt(1));
                } else {
                    throw new SQLException("Creating session failed, no ID obtained.");
                }
            }
        }
        return session;
    }

    @Override
    public Session findById(Integer id) throws SQLException {
        String sql = """
            SELECT s.*, c.coach_name, cl.client_name, a.full_name as created_by_name
            FROM sessions s
            JOIN coaches c ON s.coach_id = c.coach_id
            JOIN clients cl ON s.client_id = cl.client_id
            JOIN admins a ON s.created_by = a.admin_id
            WHERE s.session_id = ?
            """;
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSession(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Session> findAll() throws SQLException {
        List<Session> sessions = new ArrayList<>();
        String sql = """
            SELECT s.*, c.coach_name, cl.client_name, a.full_name as created_by_name
            FROM sessions s
            JOIN coaches c ON s.coach_id = c.coach_id
            JOIN clients cl ON s.client_id = cl.client_id
            JOIN admins a ON s.created_by = a.admin_id
            ORDER BY s.start_at DESC
            """;
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                sessions.add(mapResultSetToSession(rs));
            }
        }
        return sessions;
    }

    @Override
    public Session update(Session session) throws SQLException {
        String sql = "UPDATE sessions SET coach_id = ?, client_id = ?, start_at = ?, end_at = ?, session_price = ?, status = ?, billable = ?, notes = ? WHERE session_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, session.getCoachId());
            stmt.setInt(2, session.getClientId());
            stmt.setTimestamp(3, Timestamp.valueOf(session.getStartAt()));
            stmt.setTimestamp(4, Timestamp.valueOf(session.getEndAt()));
            stmt.setBigDecimal(5, session.getSessionPrice());
            stmt.setString(6, session.getStatus().getValue());
            stmt.setBoolean(7, session.isBillable());
            stmt.setString(8, session.getNotes());
            stmt.setInt(9, session.getSessionId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating session failed, no rows affected.");
            }
        }
        return session;
    }

    @Override
    public boolean delete(Integer id) throws SQLException {
        String sql = "DELETE FROM sessions WHERE session_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<Session> findByCoach(Integer coachId, LocalDateTime startDate, LocalDateTime endDate) throws SQLException {
        List<Session> sessions = new ArrayList<>();
        String sql = """
            SELECT s.*, c.coach_name, cl.client_name, a.full_name as created_by_name
            FROM sessions s
            JOIN coaches c ON s.coach_id = c.coach_id
            JOIN clients cl ON s.client_id = cl.client_id
            JOIN admins a ON s.created_by = a.admin_id
            WHERE s.coach_id = ? AND s.start_at >= ? AND s.start_at <= ?
            ORDER BY s.start_at
            """;
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, coachId);
            stmt.setTimestamp(2, Timestamp.valueOf(startDate));
            stmt.setTimestamp(3, Timestamp.valueOf(endDate));
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    sessions.add(mapResultSetToSession(rs));
                }
            }
        }
        return sessions;
    }

    public List<Session> findByClient(Integer clientId, LocalDateTime startDate, LocalDateTime endDate) throws SQLException {
        List<Session> sessions = new ArrayList<>();
        String sql = """
            SELECT s.*, c.coach_name, cl.client_name, a.full_name as created_by_name
            FROM sessions s
            JOIN coaches c ON s.coach_id = c.coach_id
            JOIN clients cl ON s.client_id = cl.client_id
            JOIN admins a ON s.created_by = a.admin_id
            WHERE s.client_id = ? AND s.start_at >= ? AND s.start_at <= ?
            ORDER BY s.start_at
            """;
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, clientId);
            stmt.setTimestamp(2, Timestamp.valueOf(startDate));
            stmt.setTimestamp(3, Timestamp.valueOf(endDate));
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    sessions.add(mapResultSetToSession(rs));
                }
            }
        }
        return sessions;
    }

    public boolean hasConflict(int coachId, LocalDateTime startAt, LocalDateTime endAt, Integer excludeSessionId) throws SQLException {
        String sql = excludeSessionId != null ?
            "SELECT COUNT(*) FROM sessions WHERE coach_id = ? AND status != 'canceled' AND ((start_at < ? AND end_at > ?) OR (start_at < ? AND end_at > ?) OR (start_at >= ? AND end_at <= ?)) AND session_id != ?" :
            "SELECT COUNT(*) FROM sessions WHERE coach_id = ? AND status != 'canceled' AND ((start_at < ? AND end_at > ?) OR (start_at < ? AND end_at > ?) OR (start_at >= ? AND end_at <= ?))";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, coachId);
            stmt.setTimestamp(2, Timestamp.valueOf(endAt));
            stmt.setTimestamp(3, Timestamp.valueOf(startAt));
            stmt.setTimestamp(4, Timestamp.valueOf(endAt));
            stmt.setTimestamp(5, Timestamp.valueOf(startAt));
            stmt.setTimestamp(6, Timestamp.valueOf(startAt));
            stmt.setTimestamp(7, Timestamp.valueOf(endAt));
            
            if (excludeSessionId != null) {
                stmt.setInt(8, excludeSessionId);
            }
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    private Session mapResultSetToSession(ResultSet rs) throws SQLException {
        Session session = new Session();
        session.setSessionId(rs.getInt("session_id"));
        session.setCoachId(rs.getInt("coach_id"));
        session.setClientId(rs.getInt("client_id"));
        
        Timestamp startTimestamp = rs.getTimestamp("start_at");
        if (startTimestamp != null) {
            session.setStartAt(startTimestamp.toLocalDateTime());
        }
        
        Timestamp endTimestamp = rs.getTimestamp("end_at");
        if (endTimestamp != null) {
            session.setEndAt(endTimestamp.toLocalDateTime());
        }
        
        session.setSessionPrice(rs.getBigDecimal("session_price"));
        session.setStatus(SessionStatus.fromString(rs.getString("status")));
        session.setBillable(rs.getBoolean("billable"));
        session.setNotes(rs.getString("notes"));
        session.setCreatedBy(rs.getInt("created_by"));
        
        Timestamp createdTimestamp = rs.getTimestamp("created_at");
        if (createdTimestamp != null) {
            session.setCreatedAt(createdTimestamp.toLocalDateTime());
        }
        
        Integer seriesId = rs.getObject("series_id", Integer.class);
        session.setSeriesId(seriesId);
        
        // Display fields
        session.setCoachName(rs.getString("coach_name"));
        session.setClientName(rs.getString("client_name"));
        session.setCreatedByName(rs.getString("created_by_name"));
        
        return session;
    }
}
