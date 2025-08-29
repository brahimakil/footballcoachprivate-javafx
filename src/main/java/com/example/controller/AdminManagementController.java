package com.example.controller;


import com.example.model.Admin;
import com.example.service.AuthService;
import com.example.dao.AdminDAO;
import com.example.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class AdminManagementController implements Initializable {

    @FXML private TableView<Admin> adminsTable;
    @FXML private TableColumn<Admin, Integer> adminIdCol;
    @FXML private TableColumn<Admin, String> adminUsernameCol;
    @FXML private TableColumn<Admin, String> adminFullNameCol;
    @FXML private TableColumn<Admin, String> adminCreatedAtCol;
    @FXML private TableColumn<Admin, Void> actionsCol;

    private AdminDAO adminDAO;
    private AuthService authService;
    private ObservableList<Admin> adminList;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        adminDAO = new AdminDAO();
        authService = new AuthService();
        adminList = FXCollections.observableArrayList();

        setupTable();
        loadAdmins();
    }

    private void setupTable() {
        adminIdCol.setCellValueFactory(new PropertyValueFactory<>("adminId"));
        adminUsernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        adminFullNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        
        adminCreatedAtCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getCreatedAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getCreatedAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        // Actions column
        actionsCol.setCellFactory(param -> new TableCell<Admin, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn);

            {
                editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px;");
                deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px;");

                editBtn.setOnAction(e -> {
                    Admin admin = getTableView().getItems().get(getIndex());
                    handleEditAdmin(admin);
                });

                deleteBtn.setOnAction(e -> {
                    Admin admin = getTableView().getItems().get(getIndex());
                    handleDeleteAdmin(admin);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Admin admin = getTableView().getItems().get(getIndex());
                    Admin currentAdmin = SessionManager.getInstance().getCurrentAdmin();
                    
                    // Don't allow deleting self
                    deleteBtn.setDisable(admin.getAdminId() == currentAdmin.getAdminId());
                    setGraphic(buttons);
                }
            }
        });

        adminsTable.setItems(adminList);
    }

    private void loadAdmins() {
        try {
            List<Admin> admins = adminDAO.findAll();
            adminList.setAll(admins);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load administrators: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddAdmin() {
        showAddAdminDialog();
    }

    @FXML
    private void handleRefresh() {
        loadAdmins();
    }

    private void handleEditAdmin(Admin admin) {
        showEditAdminDialog(admin);
    }

    private void handleDeleteAdmin(Admin admin) {
        Admin currentAdmin = SessionManager.getInstance().getCurrentAdmin();
        
        if (admin.getAdminId() == currentAdmin.getAdminId()) {
            showAlert("Error", "You cannot delete your own account.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Administrator");
        alert.setHeaderText("Are you sure you want to delete this administrator?");
        alert.setContentText("Admin: " + admin.getFullName() + " (" + admin.getUsername() + ")" + 
                           "\nThis action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                adminDAO.delete(admin.getAdminId());
                loadAdmins();
                showAlert("Success", "Administrator deleted successfully!");
            } catch (SQLException e) {
                showAlert("Error", "Failed to delete administrator: " + e.getMessage());
            }
        }
    }

    private void showAddAdminDialog() {
        TextInputDialog usernameDialog = new TextInputDialog();
        usernameDialog.setTitle("Add Administrator");
        usernameDialog.setHeaderText("Enter administrator details");
        usernameDialog.setContentText("Username:");

        Optional<String> usernameResult = usernameDialog.showAndWait();
        if (!usernameResult.isPresent() || usernameResult.get().trim().isEmpty()) {
            return;
        }

        TextInputDialog fullNameDialog = new TextInputDialog();
        fullNameDialog.setTitle("Add Administrator");
        fullNameDialog.setHeaderText("Enter administrator details");
        fullNameDialog.setContentText("Full Name:");

        Optional<String> fullNameResult = fullNameDialog.showAndWait();
        if (!fullNameResult.isPresent() || fullNameResult.get().trim().isEmpty()) {
            return;
        }

        TextInputDialog passwordDialog = new TextInputDialog();
        passwordDialog.setTitle("Add Administrator");
        passwordDialog.setHeaderText("Enter administrator details");
        passwordDialog.setContentText("Password:");

        Optional<String> passwordResult = passwordDialog.showAndWait();
        if (!passwordResult.isPresent() || passwordResult.get().trim().isEmpty()) {
            return;
        }

        String username = usernameResult.get().trim();
        String fullName = fullNameResult.get().trim();
        String password = passwordResult.get().trim();

        if (authService.registerAdmin(username, password, fullName)) {
            loadAdmins();
            showAlert("Success", "Administrator added successfully!");
        } else {
            showAlert("Error", "Failed to add administrator. Username might already exist.");
        }
    }

    private void showEditAdminDialog(Admin admin) {
        TextInputDialog dialog = new TextInputDialog(admin.getFullName());
        dialog.setTitle("Edit Administrator");
        dialog.setHeaderText("Edit administrator details");
        dialog.setContentText("Full Name:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            try {
                admin.setFullName(result.get().trim());
                adminDAO.update(admin);
                loadAdmins();
                showAlert("Success", "Administrator updated successfully!");
            } catch (SQLException e) {
                showAlert("Error", "Failed to update administrator: " + e.getMessage());
            }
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
