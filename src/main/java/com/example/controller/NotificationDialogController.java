package com.example.controller;

import com.example.model.Session;
import com.example.util.EmailNotificationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

public class NotificationDialogController {

    @FXML private Text sessionDetailsText;
    @FXML private Button notifyClientBtn;
    @FXML private Button notifyCoachBtn;
    @FXML private Button cancelBtn;

    private Session session;

    public void setSession(Session session) {
        this.session = session;
        updateSessionDetails();
    }

    private void updateSessionDetails() {
        if (session != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");
            String details = String.format("Session: %s\nCoach: %s\nClient: %s\nDate: %s\nPrice: $%s",
                "Session #" + session.getSessionId(),
                session.getCoachName() != null ? session.getCoachName() : "N/A",
                session.getClientName() != null ? session.getClientName() : "N/A",
                session.getStartAt() != null ? session.getStartAt().format(formatter) : "N/A",
                session.getSessionPrice() != null ? session.getSessionPrice().toString() : "N/A"
            );
            sessionDetailsText.setText(details);
        }
    }

    @FXML
    private void handleNotifyClient() {
        try {
            EmailNotificationUtil.notifyClient(session);
            showAlert("Success", "Gmail opened with client notification email ready to send!");
            closeDialog();
        } catch (Exception e) {
            showAlert("Error", "Failed to open client notification: " + e.getMessage());
        }
    }

    @FXML
    private void handleNotifyCoach() {
        try {
            EmailNotificationUtil.notifyCoach(session);
            showAlert("Success", "Gmail opened with coach notification email ready to send!");
            closeDialog();
        } catch (Exception e) {
            showAlert("Error", "Failed to open coach notification: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(title.equals("Success") ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void closeDialog() {
        Stage stage = (Stage) cancelBtn.getScene().getWindow();
        stage.close();
    }
}
