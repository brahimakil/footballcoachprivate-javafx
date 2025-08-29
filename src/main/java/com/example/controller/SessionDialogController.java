package com.example.controller;

import com.example.model.*;
import com.example.service.CoachService;
import com.example.service.ClientService;
import com.example.service.SessionService;
import com.example.util.SessionManager;
import com.example.util.SearchableComboBox;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.ResourceBundle;

public class SessionDialogController implements Initializable {

    @FXML private Text titleText;
    @FXML private ComboBox<Coach> coachComboBox;
    @FXML private ComboBox<Client> clientComboBox;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<Integer> startHourComboBox;
    @FXML private ComboBox<Integer> startMinuteComboBox;
    @FXML private ComboBox<Integer> endHourComboBox;
    @FXML private ComboBox<Integer> endMinuteComboBox;
    @FXML private TextField priceField;
    @FXML private ComboBox<SessionStatus> statusComboBox;
    @FXML private TextArea notesArea;
    @FXML private CheckBox billableCheckBox;
    @FXML private Label errorLabel;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    private SessionService sessionService;
    private CoachService coachService;
    private ClientService clientService;
    private Session currentSession;
    
    // Searchable ComboBox instances
    private SearchableComboBox<Coach> searchableCoachComboBox;
    private SearchableComboBox<Client> searchableClientComboBox;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        sessionService = new SessionService();
        coachService = new CoachService();
        clientService = new ClientService();

        setupComboBoxes();
        setupSearchableComboBoxes();
        setupValidation();
        loadData();
    }

    private void setupComboBoxes() {
        // Time combo boxes
        for (int i = 6; i <= 22; i++) {
            startHourComboBox.getItems().add(i);
            endHourComboBox.getItems().add(i);
        }
        
        for (int i = 0; i < 60; i += 15) {
            startMinuteComboBox.getItems().add(i);
            endMinuteComboBox.getItems().add(i);
        }

        // Status combo box
        statusComboBox.setItems(FXCollections.observableArrayList(SessionStatus.values()));
        statusComboBox.setValue(SessionStatus.SCHEDULED);

        // Set default date to today
        datePicker.setValue(LocalDate.now());
    }
    
    private void setupSearchableComboBoxes() {
        // Initialize searchable ComboBoxes
        searchableCoachComboBox = new SearchableComboBox<>(coachComboBox, Coach::getCoachName);
        searchableClientComboBox = new SearchableComboBox<>(clientComboBox, Client::getClientName);
        
        // Set prompt texts
        searchableCoachComboBox.setPromptText("Type to search coaches...");
        searchableClientComboBox.setPromptText("Type to search clients...");
    }

    private void setupValidation() {
        // Price field validation
        priceField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*(\\.\\d{0,2})?")) {
                priceField.setText(oldVal);
            }
        });
    }

    private void loadData() {
        try {
            // Load coaches and clients
            List<Coach> coaches = coachService.getAllCoaches();
            List<Client> clients = clientService.getAllClients();
            
            // Set items for searchable ComboBoxes
            searchableCoachComboBox.setItems(coaches);
            searchableClientComboBox.setItems(clients);
            
        } catch (SQLException e) {
            showError("Failed to load data: " + e.getMessage());
        }
    }

    public void setSession(Session session) {
        this.currentSession = session;
        
        if (session == null) {
            titleText.setText("Schedule Session");
            saveButton.setText("Schedule");
        } else {
            titleText.setText("Edit Session");
            saveButton.setText("Update");
            populateFields();
        }
    }

    private void populateFields() {
        if (currentSession != null) {
            // Find and select coach
            try {
                List<Coach> coaches = coachService.getAllCoaches();
                coaches.stream()
                    .filter(c -> c.getCoachId() == currentSession.getCoachId())
                    .findFirst()
                    .ifPresent(searchableCoachComboBox::setValue);
                
                // Find and select client
                List<Client> clients = clientService.getAllClients();
                clients.stream()
                    .filter(c -> c.getClientId() == currentSession.getClientId())
                    .findFirst()
                    .ifPresent(searchableClientComboBox::setValue);
            } catch (SQLException e) {
                showError("Failed to load data for editing: " + e.getMessage());
            }
            
            if (currentSession.getStartAt() != null) {
                datePicker.setValue(currentSession.getStartAt().toLocalDate());
                startHourComboBox.setValue(currentSession.getStartAt().getHour());
                startMinuteComboBox.setValue(currentSession.getStartAt().getMinute());
            }
            
            if (currentSession.getEndAt() != null) {
                endHourComboBox.setValue(currentSession.getEndAt().getHour());
                endMinuteComboBox.setValue(currentSession.getEndAt().getMinute());
            }
            
            if (currentSession.getSessionPrice() != null) {
                priceField.setText(currentSession.getSessionPrice().toString());
            }
            
            statusComboBox.setValue(currentSession.getStatus());
            notesArea.setText(currentSession.getNotes());
            billableCheckBox.setSelected(currentSession.isBillable());
        }
    }

    @FXML
    private void handleSave() {
        if (!validateInput()) {
            return;
        }

        try {
            Session session = currentSession != null ? currentSession : new Session();
            
            Coach selectedCoach = searchableCoachComboBox.getValue();
            Client selectedClient = searchableClientComboBox.getValue();
            
            session.setCoachId(selectedCoach.getCoachId());
            session.setClientId(selectedClient.getClientId());
            
            LocalDate date = datePicker.getValue();
            LocalTime startTime = LocalTime.of(startHourComboBox.getValue(), startMinuteComboBox.getValue());
            LocalTime endTime = LocalTime.of(endHourComboBox.getValue(), endMinuteComboBox.getValue());
            
            session.setStartAt(LocalDateTime.of(date, startTime));
            session.setEndAt(LocalDateTime.of(date, endTime));
            session.setSessionPrice(new BigDecimal(priceField.getText()));
            session.setStatus(statusComboBox.getValue());
            session.setNotes(notesArea.getText().trim());
            session.setBillable(billableCheckBox.isSelected());

            // Set created by if new session
            if (currentSession == null) {
                session.setCreatedBy(SessionManager.getInstance().getCurrentAdmin().getAdminId());
            }

            sessionService.saveSession(session);
            closeDialog();

        } catch (SQLException e) {
            showError("Failed to save session: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private boolean validateInput() {
        if (searchableCoachComboBox.getValue() == null) {
            showError("Please select a coach.");
            return false;
        }

        if (searchableClientComboBox.getValue() == null) {
            showError("Please select a client.");
            return false;
        }

        if (datePicker.getValue() == null) {
            showError("Please select a date.");
            return false;
        }

        if (startHourComboBox.getValue() == null || startMinuteComboBox.getValue() == null) {
            showError("Please select start time.");
            return false;
        }

        if (endHourComboBox.getValue() == null || endMinuteComboBox.getValue() == null) {
            showError("Please select end time.");
            return false;
        }

        if (priceField.getText().trim().isEmpty()) {
            showError("Please enter session price.");
            return false;
        }

        // Validate time order
        LocalTime startTime = LocalTime.of(startHourComboBox.getValue(), startMinuteComboBox.getValue());
        LocalTime endTime = LocalTime.of(endHourComboBox.getValue(), endMinuteComboBox.getValue());
        
        if (!startTime.isBefore(endTime)) {
            showError("End time must be after start time.");
            return false;
        }

        try {
            BigDecimal price = new BigDecimal(priceField.getText());
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                showError("Price cannot be negative.");
                return false;
            }
        } catch (NumberFormatException e) {
            showError("Please enter a valid price.");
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