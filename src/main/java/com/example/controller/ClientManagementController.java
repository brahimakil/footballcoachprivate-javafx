package com.example.controller;

import com.example.model.Client;
import com.example.model.Gender;
import com.example.service.AuthService;
import com.example.service.ClientService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class ClientManagementController implements Initializable {

    @FXML private TextField searchField;
    @FXML private TableView<Client> clientsTable;
    @FXML private TableColumn<Client, Integer> clientIdCol;
    @FXML private TableColumn<Client, String> clientNameCol;
    @FXML private TableColumn<Client, Integer> clientAgeCol;
    @FXML private TableColumn<Client, String> clientGenderCol;
    @FXML private TableColumn<Client, String> clientPhoneCol;
    @FXML private TableColumn<Client, String> clientEmailCol;
    @FXML private TableColumn<Client, String> clientLoginCol;
    @FXML private TableColumn<Client, Void> actionsCol;

    private ClientService clientService;
    private AuthService authService;
    private ObservableList<Client> clientList;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        clientService = new ClientService();
        authService = new AuthService();
        clientList = FXCollections.observableArrayList();

        setupTable();
        loadClients();
    }

    private void setupTable() {
        clientIdCol.setCellValueFactory(new PropertyValueFactory<>("clientId"));
        clientNameCol.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        clientAgeCol.setCellValueFactory(new PropertyValueFactory<>("clientAge"));
        
        clientGenderCol.setCellValueFactory(cellData -> {
            Gender gender = cellData.getValue().getClientGender();
            return new javafx.beans.property.SimpleStringProperty(
                gender != null ? gender.getDisplayName() : ""
            );
        });
        
        clientPhoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        clientEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        
        clientLoginCol.setCellValueFactory(cellData -> {
            boolean canLogin = cellData.getValue().isCanLogin();
            return new javafx.beans.property.SimpleStringProperty(canLogin ? "Yes" : "No");
        });

        // Actions column with buttons
        actionsCol.setCellFactory(param -> new TableCell<Client, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final Button loginBtn = new Button("Login Setup");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn, loginBtn);

            {
                editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px;");
                deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px;");
                loginBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 10px;");

                editBtn.setOnAction(e -> {
                    Client client = getTableView().getItems().get(getIndex());
                    handleEditClient(client);
                });

                deleteBtn.setOnAction(e -> {
                    Client client = getTableView().getItems().get(getIndex());
                    handleDeleteClient(client);
                });

                loginBtn.setOnAction(e -> {
                    Client client = getTableView().getItems().get(getIndex());
                    handleSetupLogin(client);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Client client = getTableView().getItems().get(getIndex());
                    loginBtn.setText(client.isCanLogin() ? "Update Login" : "Setup Login");
                    setGraphic(buttons);
                }
            }
        });

        clientsTable.setItems(clientList);
    }

    private void loadClients() {
        try {
            List<Client> clients = clientService.getAllClients();
            clientList.setAll(clients);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load clients: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            loadClients();
            return;
        }

        try {
            List<Client> searchResults = clientService.searchClientsByName(searchText);
            clientList.setAll(searchResults);
        } catch (SQLException e) {
            showAlert("Error", "Search failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddClient() {
        showClientDialog(null);
    }

    @FXML
    private void handleRefresh() {
        loadClients();
    }

    private void handleEditClient(Client client) {
        showClientDialog(client);
    }

    private void handleDeleteClient(Client client) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Client");
        alert.setHeaderText("Are you sure you want to delete this client?");
        alert.setContentText("Client: " + client.getClientName() + "\nThis action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                clientService.deleteClient(client.getClientId());
                loadClients();
                showAlert("Success", "Client deleted successfully!");
            } catch (SQLException e) {
                showAlert("Error", "Failed to delete client: " + e.getMessage());
            }
        }
    }

    private void handleSetupLogin(Client client) {
        showLoginSetupDialog(client);
    }

    private void showClientDialog(Client client) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ClientDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            ClientDialogController controller = loader.getController();
            controller.setClient(client);

            Stage stage = new Stage();
            stage.setTitle(client == null ? "Add Client" : "Edit Client");
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.showAndWait();

            // Refresh the table after dialog closes
            loadClients();
        } catch (IOException e) {
            showAlert("Error", "Failed to open client dialog: " + e.getMessage());
        }
    }

    private void showLoginSetupDialog(Client client) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LoginSetupDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            LoginSetupDialogController controller = loader.getController();
            controller.setClient(client);

            Stage stage = new Stage();
            stage.setTitle("Setup Login for " + client.getClientName());
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.showAndWait();

            // Refresh the table after dialog closes
            loadClients();
        } catch (IOException e) {
            showAlert("Error", "Failed to open login setup dialog: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
