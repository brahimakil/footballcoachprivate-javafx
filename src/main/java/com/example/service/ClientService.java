package com.example.service;

import com.example.dao.ClientDAO;
import com.example.model.Client;
import java.sql.SQLException;
import java.util.List;

public class ClientService {
    private ClientDAO clientDAO;

    public ClientService() {
        this.clientDAO = new ClientDAO();
    }

    public List<Client> getAllClients() throws SQLException {
        return clientDAO.findAll();
    }

    public Client getClientById(int id) throws SQLException {
        return clientDAO.findById(id);
    }

    public Client saveClient(Client client) throws SQLException {
        // Validate email uniqueness
        if (client.getEmail() != null && !client.getEmail().trim().isEmpty()) {
            if (clientDAO.emailExists(client.getEmail(), client.getClientId() > 0 ? client.getClientId() : null)) {
                throw new IllegalArgumentException("Email already exists");
            }
        }

        if (client.getClientId() > 0) {
            return clientDAO.update(client);
        } else {
            return clientDAO.save(client);
        }
    }

    public boolean deleteClient(int id) throws SQLException {
        return clientDAO.delete(id);
    }

    public List<Client> searchClientsByName(String name) throws SQLException {
        return clientDAO.findByName(name);
    }

    public boolean validateClient(Client client) {
        if (client.getClientName() == null || client.getClientName().trim().isEmpty()) {
            return false;
        }
        if (client.getEmail() != null && !client.getEmail().trim().isEmpty()) {
            return client.getEmail().matches("^[A-Za-z0-9+_.-]+@(.+)$");
        }
        return true;
    }
}
