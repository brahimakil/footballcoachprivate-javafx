package com.example.controller;

import com.example.MainApp;
import com.example.model.UserType;
import com.example.service.AuthService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private ComboBox<UserType> userTypeComboBox;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;
    @FXML private HBox registerLinkBox;
    @FXML private Hyperlink registerLink;

    private AuthService authService;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        authService = new AuthService();
        
        // Setup user type combobox
        userTypeComboBox.setItems(FXCollections.observableArrayList(UserType.values()));
        userTypeComboBox.setValue(UserType.ADMIN); // Default to admin
        
        // Show/hide register link based on user type
        userTypeComboBox.setOnAction(e -> {
            UserType selectedType = userTypeComboBox.getValue();
            registerLinkBox.setVisible(selectedType == UserType.ADMIN);
        });
        
        // Add enter key support
        usernameField.setOnKeyPressed(this::handleKeyPressed);
        passwordField.setOnKeyPressed(this::handleKeyPressed);
        
        // Focus on username field
        usernameField.requestFocus();
    }

    @FXML
    private void handleLogin() {
        UserType userType = userTypeComboBox.getValue();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (userType == null) {
            showError("Please select a user type");
            return;
        }

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields");
            return;
        }

        if (authService.login(username, password, userType)) {
            // Navigate based on user type
            switch (userType) {
                case ADMIN:
                    MainApp.switchScene("Dashboard.fxml", "Admin Dashboard");
                    break;
                case COACH:
                    MainApp.switchScene("CoachDashboard.fxml", "Coach Dashboard");
                    break;
                case CLIENT:
                    MainApp.switchScene("ClientDashboard.fxml", "Client Dashboard");
                    break;
            }
        } else {
            showError("Invalid credentials or access denied");
            passwordField.clear();
        }
    }

    @FXML
    private void handleRegister() {
        MainApp.switchScene("Register.fxml", "Register Admin");
    }

    private void handleKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            handleLogin();
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}



