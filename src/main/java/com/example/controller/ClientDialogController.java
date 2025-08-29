package com.example.controller;

import com.example.model.Client;
import com.example.model.Gender;
import com.example.service.ClientService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class ClientDialogController implements Initializable {

    @FXML private Text titleText;
    @FXML private TextField nameField;
    @FXML private TextField ageField;
    @FXML private ComboBox<Gender> genderComboBox;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private Label errorLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private ClientService clientService;
    private Client currentClient;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        clientService = new ClientService();
        
        // Setup gender combobox
        genderComboBox.setItems(FXCollections.observableArrayList(Gender.values()));
        
        // Add input validation
        ageField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) {
                ageField.setText(newVal.replaceAll("[^\\d]", ""));
            }
        });
    }

    public void setClient(Client client) {
        this.currentClient = client;
        
        if (client == null) {
            titleText.setText("Add Client");
            saveButton.setText("Add Client");
        } else {
            titleText.setText("Edit Client");
            saveButton.setText("Update Client");
            populateFields();
        }
    }

    private void populateFields() {
        if (currentClient != null) {
            nameField.setText(currentClient.getClientName());
            
            if (currentClient.getClientAge() != null) {
                ageField.setText(currentClient.getClientAge().toString());
            }
            
            genderComboBox.setValue(currentClient.getClientGender());
            phoneField.setText(currentClient.getPhone());
            emailField.setText(currentClient.getEmail());
        }
    }

    @FXML
    private void handleSave() {
        if (!validateInput()) {
            return;
        }

        try {
            Client client = currentClient != null ? currentClient : new Client();
            
            client.setClientName(nameField.getText().trim());
            
            String ageText = ageField.getText().trim();
            if (!ageText.isEmpty()) {
                client.setClientAge(Integer.valueOf(ageText));
            } else {
                client.setClientAge(null);
            }
            
            client.setClientGender(genderComboBox.getValue());
            client.setPhone(phoneField.getText().trim());
            client.setEmail(emailField.getText().trim());

            clientService.saveClient(client);
            
            // Close dialog
            closeDialog();

        } catch (SQLException e) {
            showError("Failed to save client: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private boolean validateInput() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showError("Client name is required.");
            return false;
        }

        String email = emailField.getText().trim();
        if (!email.isEmpty() && !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            showError("Please enter a valid email address.");
            return false;
        }

        return true;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void closeDialog() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}