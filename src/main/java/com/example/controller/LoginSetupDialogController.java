package com.example.controller;

import com.example.model.Coach;
import com.example.model.Client;
import com.example.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginSetupDialogController implements Initializable {

    @FXML private Text titleText;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private CheckBox enableLoginCheckBox;
    @FXML private Label errorLabel;
    @FXML private Label successLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private Coach coach;
    private Client client;
    private AuthService authService;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        authService = new AuthService();
    }

    public void setCoach(Coach coach) {
        this.coach = coach;
        this.client = null;
        titleText.setText("Setup Login for " + coach.getCoachName());
        
        if (coach.getUsername() != null) {
            usernameField.setText(coach.getUsername());
            enableLoginCheckBox.setSelected(coach.isCanLogin());
            saveButton.setText("Update Login");
        }
    }

    public void setClient(Client client) {
        this.client = client;
        this.coach = null;
        titleText.setText("Setup Login for " + client.getClientName());
        
        if (client.getUsername() != null) {
            usernameField.setText(client.getUsername());
            enableLoginCheckBox.setSelected(client.isCanLogin());
            saveButton.setText("Update Login");
        }
    }

    @FXML
    private void handleSave() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        String confirmPassword = confirmPasswordField.getText().trim();
        boolean enableLogin = enableLoginCheckBox.isSelected();

        if (username.isEmpty()) {
            showError("Username cannot be empty.");
            return;
        }
        if (password.isEmpty()) {
            showError("Password cannot be empty.");
            return;
        }
        if (password.length() < 6) {
            showError("Password must be at least 6 characters long.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError("Passwords do not match.");
            return;
        }

        try {
            boolean success = false;
            
            if (coach != null) {
                success = authService.setupCoachLogin(coach.getCoachId(), username, password);
            } else if (client != null) {
                success = authService.setupClientLogin(client.getClientId(), username, password);
            }

            if (success) {
                showSuccess("Login setup successful!");
                // Close dialog after a short delay
                new Thread(() -> {
                    try {
                        Thread.sleep(1500);
                        javafx.application.Platform.runLater(this::closeDialog);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            } else {
                showError("Username already exists. Please choose a different username.");
            }
        } catch (Exception e) {
            showError("Failed to setup login: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        successLabel.setVisible(false);
    }

    private void showSuccess(String message) {
        successLabel.setText(message);
        successLabel.setVisible(true);
        errorLabel.setVisible(false);
    }

    private void closeDialog() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}