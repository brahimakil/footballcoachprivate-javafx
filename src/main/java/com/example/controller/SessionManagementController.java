package com.example.controller;

import com.example.model.Session;
import com.example.model.SessionStatus;
import com.example.service.SessionService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import com.example.util.EmailNotificationUtil;
import javafx.scene.layout.VBox;

public class SessionManagementController implements Initializable {

    @FXML private ComboBox<SessionStatus> filterComboBox;
    
    // Statistics
    @FXML private Text totalSessionsText;
    @FXML private Text scheduledSessionsText;
    @FXML private Text completedSessionsText;
    @FXML private Text totalRevenueText;

    // Sessions table
    @FXML private TableView<Session> sessionsTable;
    @FXML private TableColumn<Session, Integer> sessionIdCol;
    @FXML private TableColumn<Session, String> sessionDateCol;
    @FXML private TableColumn<Session, String> sessionTimeCol;
    @FXML private TableColumn<Session, String> sessionCoachCol;
    @FXML private TableColumn<Session, String> sessionClientCol;
    @FXML private TableColumn<Session, String> sessionPriceCol;
    @FXML private TableColumn<Session, String> sessionStatusCol;
    @FXML private TableColumn<Session, String> sessionNotesCol;
    @FXML private TableColumn<Session, Void> actionsCol;

    private SessionService sessionService;
    private ObservableList<Session> sessionList;
    private List<Session> allSessions;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        sessionService = new SessionService();
        sessionList = FXCollections.observableArrayList();

        setupFilterComboBox();
        setupTable();
        loadSessions();
    }

    private void setupFilterComboBox() {
        ObservableList<SessionStatus> statusList = FXCollections.observableArrayList(SessionStatus.values());
        statusList.add(0, null); // Add "All" option
        filterComboBox.setItems(statusList);
        
        filterComboBox.setConverter(new javafx.util.StringConverter<SessionStatus>() {
            @Override
            public String toString(SessionStatus status) {
                return status == null ? "All Sessions" : status.toString();
            }

            @Override
            public SessionStatus fromString(String string) {
                return string.equals("All Sessions") ? null : SessionStatus.valueOf(string.toUpperCase());
            }
        });

        filterComboBox.setValue(null); // Default to "All"
        filterComboBox.setOnAction(e -> filterSessions());
    }

    private void setupTable() {
        sessionIdCol.setCellValueFactory(new PropertyValueFactory<>("sessionId"));
        
        sessionDateCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("MMM dd"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        sessionTimeCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null && cellData.getValue().getEndAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("HH:mm")) + 
                    " - " + cellData.getValue().getEndAt().format(DateTimeFormatter.ofPattern("HH:mm"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        sessionCoachCol.setCellValueFactory(new PropertyValueFactory<>("coachName"));
        sessionClientCol.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        
        sessionPriceCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getSessionPrice() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    "$" + cellData.getValue().getSessionPrice().toString()
                );
            }
            return new javafx.beans.property.SimpleStringProperty("$0");
        });

        sessionStatusCol.setCellValueFactory(cellData -> {
            SessionStatus status = cellData.getValue().getStatus();
            return new javafx.beans.property.SimpleStringProperty(status != null ? status.toString() : "");
        });

        sessionNotesCol.setCellValueFactory(new PropertyValueFactory<>("notes"));

        // Actions column - UPDATE THIS PART
        actionsCol.setCellFactory(param -> new TableCell<Session, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button cancelBtn = new Button("Cancel");
            private final Button notifyBtn = new Button("Notify");
            private final HBox buttons = new HBox(5, editBtn, cancelBtn, notifyBtn);

            {
                editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px;");
                cancelBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px;");
                notifyBtn.setStyle("-fx-background-color: #f39c12; -fx-text-fill: white; -fx-font-size: 10px;");

                editBtn.setOnAction(e -> {
                    Session session = getTableView().getItems().get(getIndex());
                    handleEditSession(session);
                });

                cancelBtn.setOnAction(e -> {
                    Session session = getTableView().getItems().get(getIndex());
                    handleCancelSession(session);
                });

                notifyBtn.setOnAction(e -> {
                    Session session = getTableView().getItems().get(getIndex());
                    handleNotifySession(session);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Session session = getTableView().getItems().get(getIndex());
                    cancelBtn.setVisible(session.getStatus() == SessionStatus.SCHEDULED);
                    setGraphic(buttons);
                }
            }
        });

        sessionsTable.setItems(sessionList);
    }

    private void loadSessions() {
        try {
            allSessions = sessionService.getAllSessions();
            updateStatistics();
            filterSessions();
        } catch (SQLException e) {
            showAlert("Error", "Failed to load sessions: " + e.getMessage());
        }
    }

    private void updateStatistics() {
        if (allSessions == null) return;

        int total = allSessions.size();
        int scheduled = (int) allSessions.stream().filter(s -> s.getStatus() == SessionStatus.SCHEDULED).count();
        int completed = (int) allSessions.stream().filter(s -> s.getStatus() == SessionStatus.COMPLETED).count();
        
        BigDecimal totalRevenue = allSessions.stream()
            .filter(s -> s.getStatus() == SessionStatus.COMPLETED && s.isBillable())
            .map(Session::getSessionPrice)
            .filter(price -> price != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        totalSessionsText.setText(String.valueOf(total));
        scheduledSessionsText.setText(String.valueOf(scheduled));
        completedSessionsText.setText(String.valueOf(completed));
        totalRevenueText.setText("$" + totalRevenue.toString());
    }

    private void filterSessions() {
        if (allSessions == null) return;

        SessionStatus selectedStatus = filterComboBox.getValue();
        List<Session> filteredSessions;

        if (selectedStatus == null) {
            filteredSessions = allSessions;
        } else {
            filteredSessions = allSessions.stream()
                .filter(s -> s.getStatus() == selectedStatus)
                .collect(Collectors.toList());
        }

        sessionList.setAll(filteredSessions);
    }

    @FXML
    private void handleAddSession() {
        showSessionDialog(null);
    }

    @FXML
    private void handleRefresh() {
        loadSessions();
    }

    private void handleEditSession(Session session) {
        showSessionDialog(session);
    }

    private void handleCancelSession(Session session) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cancel Session");
        alert.setHeaderText("Are you sure you want to cancel this session?");
        alert.setContentText("Session: " + session.getCoachName() + " with " + session.getClientName() + 
                           "\nDate: " + session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")));

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                session.setStatus(SessionStatus.CANCELED);
                sessionService.saveSession(session);
                loadSessions();
                showAlert("Success", "Session cancelled successfully!");
            } catch (SQLException e) {
                showAlert("Error", "Failed to cancel session: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                showAlert("Error", e.getMessage());
            }
        }
    }

    private void showSessionDialog(Session session) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/SessionDialog.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            SessionDialogController controller = loader.getController();
            controller.setSession(session);

            Stage stage = new Stage();
            stage.setTitle(session == null ? "Schedule Session" : "Edit Session");
            stage.setScene(scene);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);

            stage.showAndWait();

            // Refresh after dialog closes
            loadSessions();
        } catch (IOException e) {
            showAlert("Error", "Failed to open session dialog: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void handleNotifySession(Session session) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/NotificationDialog.fxml"));
            VBox dialogRoot = loader.load();

            NotificationDialogController controller = loader.getController();
            controller.setSession(session);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Send Notification");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(sessionsTable.getScene().getWindow());
            dialogStage.setScene(new Scene(dialogRoot));
            dialogStage.setResizable(false);
            dialogStage.showAndWait();

        } catch (Exception e) {
            showAlert("Error", "Failed to open notification dialog: " + e.getMessage());
        }
    }
}
