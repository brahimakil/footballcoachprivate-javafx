package com.example.dao;

import com.example.model.Client;
import com.example.model.Gender;
import com.example.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO implements BaseDAO<Client, Integer> {

    @Override
    public Client save(Client client) throws SQLException {
        String sql = "INSERT INTO clients (client_name, client_age, client_gender, phone, email, username, password_hash, can_login) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, client.getClientName());
            stmt.setObject(2, client.getClientAge());
            stmt.setString(3, client.getClientGender() != null ? client.getClientGender().getDisplayName() : null);
            stmt.setString(4, client.getPhone());
            stmt.setString(5, client.getEmail());
            stmt.setString(6, client.getUsername());
            stmt.setString(7, client.getPasswordHash());
            stmt.setBoolean(8, client.isCanLogin());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating client failed, no rows affected.");
            }
            
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    client.setClientId(generatedKeys.getInt(1));
                } else {
                    throw new SQLException("Creating client failed, no ID obtained.");
                }
            }
        }
        return client;
    }

    @Override
    public Client findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM clients WHERE client_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToClient(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Client> findAll() throws SQLException {
        List<Client> clients = new ArrayList<>();
        String sql = "SELECT * FROM clients ORDER BY client_name";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                clients.add(mapResultSetToClient(rs));
            }
        }
        return clients;
    }

    @Override
    public Client update(Client client) throws SQLException {
        String sql = "UPDATE clients SET client_name = ?, client_age = ?, client_gender = ?, phone = ?, email = ? WHERE client_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, client.getClientName());
            stmt.setObject(2, client.getClientAge());
            stmt.setString(3, client.getClientGender() != null ? client.getClientGender().getDisplayName() : null);
            stmt.setString(4, client.getPhone());
            stmt.setString(5, client.getEmail());
            stmt.setInt(6, client.getClientId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating client failed, no rows affected.");
            }
        }
        return client;
    }

    public Client updateLoginCredentials(Client client) throws SQLException {
        String sql = "UPDATE clients SET username = ?, password_hash = ?, can_login = ? WHERE client_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, client.getUsername());
            stmt.setString(2, client.getPasswordHash());
            stmt.setBoolean(3, client.isCanLogin());
            stmt.setInt(4, client.getClientId());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating client login credentials failed, no rows affected.");
            }
        }
        return client;
    }

    @Override
    public boolean delete(Integer id) throws SQLException {
        String sql = "DELETE FROM clients WHERE client_id = ?";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public List<Client> findByName(String name) throws SQLException {
        List<Client> clients = new ArrayList<>();
        String sql = "SELECT * FROM clients WHERE client_name LIKE ? ORDER BY client_name";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, "%" + name + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    clients.add(mapResultSetToClient(rs));
                }
            }
        }
        return clients;
    }

    public Client findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM clients WHERE username = ? AND can_login = true";
        
        try (Connection conn = DatabaseConnection.getDBConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToClient(rs);
                }
            }
        }
        return null;
    }

    public boolean emailExists(String email, Integer excludeId) throws SQLException {
        String sql = excludeId != null ? 
            "SELECT COUNT(*) FROM clients WHERE email = ? AND client_id != ?" :
            "SELECT COUNT(*) FROM clients WHERE email = ?";
        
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

    public boolean usernameExists(String username, Integer excludeId) throws SQLException {
        String sql = excludeId != null ? 
            "SELECT COUNT(*) FROM clients WHERE username = ? AND client_id != ?" :
            "SELECT COUNT(*) FROM clients WHERE username = ?";
        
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

    private Client mapResultSetToClient(ResultSet rs) throws SQLException {
        Client client = new Client();
        client.setClientId(rs.getInt("client_id"));
        client.setClientName(rs.getString("client_name"));
        
        Integer age = rs.getObject("client_age", Integer.class);
        client.setClientAge(age);
        
        String genderStr = rs.getString("client_gender");
        if (genderStr != null) {
            client.setClientGender(Gender.fromString(genderStr));
        }
        
        client.setPhone(rs.getString("phone"));
        client.setEmail(rs.getString("email"));
        
        // Login credentials
        client.setUsername(rs.getString("username"));
        client.setPasswordHash(rs.getString("password_hash"));
        client.setCanLogin(rs.getBoolean("can_login"));
        
        Timestamp timestamp = rs.getTimestamp("created_at");
        if (timestamp != null) {
            client.setCreatedAt(timestamp.toLocalDateTime());
        }
        
        return client;
    }
}
