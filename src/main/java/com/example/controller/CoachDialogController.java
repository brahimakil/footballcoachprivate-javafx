package com.example.controller;

import com.example.model.Coach;
import com.example.model.Gender;
import com.example.service.CoachService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class CoachDialogController implements Initializable {

    @FXML private Text titleText;
    @FXML private TextField nameField;
    @FXML private TextField ageField;
    @FXML private ComboBox<Gender> genderComboBox;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField specialtyField;
    @FXML private Label errorLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private CoachService coachService;
    private Coach currentCoach;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        coachService = new CoachService();
        
        // Setup gender combobox
        genderComboBox.setItems(FXCollections.observableArrayList(Gender.values()));
        
        // Add input validation
        ageField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) {
                ageField.setText(newVal.replaceAll("[^\\d]", ""));
            }
        });
    }

    public void setCoach(Coach coach) {
        this.currentCoach = coach;
        
        if (coach == null) {
            titleText.setText("Add Coach");
            saveButton.setText("Add Coach");
        } else {
            titleText.setText("Edit Coach");
            saveButton.setText("Update Coach");
            populateFields();
        }
    }

    private void populateFields() {
        if (currentCoach != null) {
            nameField.setText(currentCoach.getCoachName());
            
            if (currentCoach.getCoachAge() != null) {
                ageField.setText(currentCoach.getCoachAge().toString());
            }
            
            genderComboBox.setValue(currentCoach.getCoachGender());
            phoneField.setText(currentCoach.getPhone());
            emailField.setText(currentCoach.getEmail());
            specialtyField.setText(currentCoach.getSpecialty());
        }
    }

    @FXML
    private void handleSave() {
        if (!validateInput()) {
            return;
        }

        try {
            Coach coach = currentCoach != null ? currentCoach : new Coach();
            
            coach.setCoachName(nameField.getText().trim());
            
            String ageText = ageField.getText().trim();
            if (!ageText.isEmpty()) {
                coach.setCoachAge(Integer.valueOf(ageText));
            } else {
                coach.setCoachAge(null);
            }
            
            coach.setCoachGender(genderComboBox.getValue());
            coach.setPhone(phoneField.getText().trim());
            coach.setEmail(emailField.getText().trim());
            coach.setSpecialty(specialtyField.getText().trim());

            coachService.saveCoach(coach);
            
            // Close dialog
            closeDialog();

        } catch (SQLException e) {
            showError("Failed to save coach: " + e.getMessage());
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
            showError("Coach name is required.");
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

