package com.example.controller;

import com.example.model.Coach;
import com.example.model.Gender;
import com.example.service.AuthService;
import com.example.service.CoachService;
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

public class CoachManagementController implements Initializable {

    @FXML private TextField searchField;
    @FXML private TableView<Coach> coachesTable;
    @FXML private TableColumn<Coach, Integer> coachIdCol;
    @FXML private TableColumn<Coach, String> coachNameCol;
    @FXML private TableColumn<Coach, Integer> coachAgeCol;
    @FXML private TableColumn<Coach, String> coachGenderCol;
    @FXML private TableColumn<Coach, String> coachPhoneCol;
    @FXML private TableColumn<Coach, String> coachEmailCol;
    @FXML private TableColumn<Coach, String> coachSpecialtyCol;
    @FXML private TableColumn<Coach, String> coachLoginCol;
    @FXML private TableColumn<Coach, Void> actionsCol;

    private CoachService coachService;
    private AuthService authService;
    private ObservableList<Coach> coachList;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        coachService = new CoachService();
        authService = new AuthService();
        coachList = FXCollections.observableArrayList();

        setupTable();
        loadCoaches();
    }

    private void setupTable() {
        coachIdCol.setCellValueFactory(new PropertyValueFactory<>("coachId"));
        coachNameCol.setCellValueFactory(new PropertyValueFactory<>("coachName"));
        coachAgeCol.setCellValueFactory(new PropertyValueFactory<>("coachAge"));
        
        coachGenderCol.setCellValueFactory(cellData -> {
            Gender gender = cellData.getValue().getCoachGender();
            return new javafx.beans.property.SimpleStringProperty(
                gender != null ? gender.getDisplayName() : ""
            );
        });
        
        coachPhoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        coachEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        coachSpecialtyCol.setCellValueFactory(new PropertyValueFactory<>("specialty"));
        
        coachLoginCol.setCellValueFactory(cellData -> {
            boolean canLogin = cellData.getValue().isCanLogin();
            return new javafx.beans.property.SimpleStringProperty(canLogin ? "Yes" : "No");
        });

        // Actions column with buttons
        actionsCol.setCellFactory(param -> new TableCell<Coach, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final Button loginBtn = new Button("Login Setup");
            private final HBox buttons = new HBox(5, editBtn, deleteBtn, loginBtn);

            {
                editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px;");
                deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px;");
                loginBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 10px;");

                editBtn.setOnAction(e -> {
                    Coach coach = getTableView().getItems().get(getIndex());
                    handleEditCoach(coach);
                });

                deleteBtn.setOnAction(e -> {
                    Coach coach = getTableView().getItems().get(getIndex());
                    handleDeleteCoach(coach);
                });

                loginBtn.setOnAction(e -> {
                    Coach coach = getTableView().getItems().get(getIndex());
                    handleSetupLogin(coach);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Coach coach = getTableView().getItems().get(getIndex());
                    loginBtn.setText(coach.isCanLogin() ? "Update Login" : "Setup Login");
                    setGraphic(buttons);
                }
            }
        });

        coachesTable.setItems(coachList);
    }

    private void loadCoaches() {
        try {
            List<Coach> coaches = coachService.getAllCoaches();
            coachList.setAll(coaches);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load coaches: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            loadCoaches();
            return;
        }

        try {
            List<Coach> searchResults = coachService.searchCoachesByName(searchText);
            coachList.setAll(searchResults);
        } catch (SQLException e) {
            showAlert("Error", "Search failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddCoach() {
        showCoachDialog(null);
    }

    @FXML
    private void handleRefresh() {
        loadCoaches();
    }

    private void handleEditCoach(Coach coach) {
        showCoachDialog(coach);
    }

    private void handleDeleteCoach(Coach coach) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Coach");
        alert.setHeaderText("Are you sure you want to delete this coach?");
        alert.setContentText("Coach: " + coach.getCoachName() + "\nThis action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                coachService.deleteCoach(coach.getCoachId());
                loadCoaches();
                showAlert("Success", "Coach deleted successfully!");
            } catch (SQLException e) {
                showAlert("Error", "Failed to delete coach: " + e.getMessage());
            }
        }
    }

    private void handleSetupLogin(Coach coach) {
        showLoginSetupDialog(coach);
    }

    private void showCoachDialog(Coach coach) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CoachDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            CoachDialogController controller = loader.getController();
            controller.setCoach(coach);

            Stage stage = new Stage();
            stage.setTitle(coach == null ? "Add Coach" : "Edit Coach");
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.showAndWait();

            // Refresh the table after dialog closes
            loadCoaches();
        } catch (IOException e) {
            showAlert("Error", "Failed to open coach dialog: " + e.getMessage());
        }
    }

    private void showLoginSetupDialog(Coach coach) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LoginSetupDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            LoginSetupDialogController controller = loader.getController();
            controller.setCoach(coach);

            Stage stage = new Stage();
            stage.setTitle("Setup Login for " + coach.getCoachName());
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.showAndWait();

            // Refresh the table after dialog closes
            loadCoaches();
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

