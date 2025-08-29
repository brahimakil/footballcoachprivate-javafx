package com.example.controller;

import com.example.MainApp;
import com.example.model.Coach;
import com.example.model.Session;
import com.example.model.SessionStatus;
import com.example.service.AuthService;
import com.example.service.SessionService;
import com.example.service.SessionStatusService;
import com.example.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.text.Text;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import java.util.ArrayList;

public class CoachDashboardController implements Initializable {

    // Header
    @FXML private Text welcomeText;

    // Statistics
    @FXML private Text todaySessionsText;
    @FXML private Text upcomingSessionsText;
    @FXML private Text thisMonthSessionsText;
    @FXML private Text monthlyEarningsText;

    // Upcoming sessions table
    @FXML private TableView<Session> upcomingSessionsTable;
    @FXML private TableColumn<Session, String> upcomingDateCol;
    @FXML private TableColumn<Session, String> upcomingTimeCol;
    @FXML private TableColumn<Session, String> upcomingClientCol;
    @FXML private TableColumn<Session, String> upcomingPriceCol;
    @FXML private TableColumn<Session, String> upcomingStatusCol;
    @FXML private TableColumn<Session, String> upcomingNotesCol;

    // Recent sessions table
    @FXML private TableView<Session> recentSessionsTable;
    @FXML private TableColumn<Session, String> recentDateCol;
    @FXML private TableColumn<Session, String> recentTimeCol;
    @FXML private TableColumn<Session, String> recentClientCol;
    @FXML private TableColumn<Session, String> recentPriceCol;
    @FXML private TableColumn<Session, String> recentStatusCol;
    @FXML private TableColumn<Session, String> recentNotesCol;

    // Add these new FXML fields after the existing ones
    @FXML private TextField clientSearchField;
    @FXML private ComboBox<SessionStatus> statusFilterComboBox;

    // Add these lists to store all sessions for filtering
    private List<Session> allUpcomingSessions = new ArrayList<>();
    private List<Session> allRecentSessions = new ArrayList<>();

    // Services
    private AuthService authService;
    private SessionService sessionService;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        authService = new AuthService();
        sessionService = new SessionService();

        setupTables();
        setupSearchAndFilters();
        loadDashboardData();

        // Start auto status update service
        SessionStatusService.getInstance();
    }

    private void setupWelcomeMessage() {
        Coach currentCoach = SessionManager.getInstance().getCurrentCoach();
        if (currentCoach != null) {
            welcomeText.setText("Welcome, " + currentCoach.getCoachName());
        }
    }

    private void setupTables() {
        // Setup upcoming sessions table
        setupSessionTable(upcomingSessionsTable, upcomingDateCol, upcomingTimeCol, 
                         upcomingClientCol, upcomingPriceCol, upcomingStatusCol, upcomingNotesCol);

        // Setup recent sessions table
        setupSessionTable(recentSessionsTable, recentDateCol, recentTimeCol, 
                         recentClientCol, recentPriceCol, recentStatusCol, recentNotesCol);
    }

    private void setupSessionTable(TableView<Session> table, 
                                 TableColumn<Session, String> dateCol,
                                 TableColumn<Session, String> timeCol,
                                 TableColumn<Session, String> clientCol,
                                 TableColumn<Session, String> priceCol,
                                 TableColumn<Session, String> statusCol,
                                 TableColumn<Session, String> notesCol) {
        
        dateCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        timeCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null && cellData.getValue().getEndAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("HH:mm")) + 
                    " - " + cellData.getValue().getEndAt().format(DateTimeFormatter.ofPattern("HH:mm"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        clientCol.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        
        priceCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getSessionPrice() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    "$" + cellData.getValue().getSessionPrice().toString()
                );
            }
            return new javafx.beans.property.SimpleStringProperty("$0.00");
        });

        statusCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStatus() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStatus().toString()
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        notesCol.setCellValueFactory(new PropertyValueFactory<>("notes"));
    }

    private void setupSearchAndFilters() {
        // Setup status filter combo box - only show COMPLETED and SCHEDULED
        statusFilterComboBox.setItems(FXCollections.observableArrayList(
            null, // "All" option
            SessionStatus.SCHEDULED,
            SessionStatus.COMPLETED
        ));
        
        // Custom cell factory for status combo box to show "All" for null
        statusFilterComboBox.setButtonCell(new ListCell<SessionStatus>() {
            @Override
            protected void updateItem(SessionStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("All Statuses");
                } else {
                    setText(item.toString());
                }
            }
        });
        
        statusFilterComboBox.setCellFactory(listView -> new ListCell<SessionStatus>() {
            @Override
            protected void updateItem(SessionStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("All Statuses");
                } else {
                    setText(item.toString());
                }
            }
        });
        
        // Add listeners for search and filter
        clientSearchField.textProperty().addListener((observable, oldValue, newValue) -> filterSessions());
        statusFilterComboBox.setOnAction(e -> filterSessions());
    }

    private void filterSessions() {
        String clientSearch = clientSearchField.getText().toLowerCase().trim();
        SessionStatus statusFilter = statusFilterComboBox.getValue();
        
        // Filter upcoming sessions - exclude CANCELED and NO_SHOW
        List<Session> filteredUpcoming = allUpcomingSessions.stream()
            .filter(session -> {
                // Only show COMPLETED and SCHEDULED sessions
                if (session.getStatus() == SessionStatus.CANCELED || 
                    session.getStatus() == SessionStatus.NO_SHOW) {
                    return false;
                }
                
                // Client name filter
                boolean matchesClient = clientSearch.isEmpty() || 
                    session.getClientName().toLowerCase().contains(clientSearch);
                
                // Status filter
                boolean matchesStatus = statusFilter == null || 
                    session.getStatus() == statusFilter;
                
                return matchesClient && matchesStatus;
            })
            .collect(Collectors.toList());
        
        // Filter recent sessions - exclude CANCELED and NO_SHOW
        List<Session> filteredRecent = allRecentSessions.stream()
            .filter(session -> {
                // Only show COMPLETED and SCHEDULED sessions
                if (session.getStatus() == SessionStatus.CANCELED || 
                    session.getStatus() == SessionStatus.NO_SHOW) {
                    return false;
                }
                
                // Client name filter
                boolean matchesClient = clientSearch.isEmpty() || 
                    session.getClientName().toLowerCase().contains(clientSearch);
                
                // Status filter
                boolean matchesStatus = statusFilter == null || 
                    session.getStatus() == statusFilter;
                
                return matchesClient && matchesStatus;
            })
            .collect(Collectors.toList());
        
        // Update tables
        upcomingSessionsTable.setItems(FXCollections.observableArrayList(filteredUpcoming));
        recentSessionsTable.setItems(FXCollections.observableArrayList(filteredRecent));
    }

    @FXML
    private void handleClearFilters() {
        clientSearchField.clear();
        statusFilterComboBox.setValue(null);
        filterSessions();
    }

    private void loadDashboardData() {
        Coach currentCoach = SessionManager.getInstance().getCurrentCoach();
        if (currentCoach == null) {
            return;
        }

        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDate today = LocalDate.now();
            LocalDateTime startOfMonth = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime endOfMonth = now.plusMonths(1).withDayOfMonth(1).minusDays(1).withHour(23).withMinute(59).withSecond(59);

            // Get all sessions for this coach
            List<Session> allSessions = sessionService.getSessionsByCoach(
                currentCoach.getCoachId(), 
                startOfMonth.minusMonths(3), // Get last 3 months + current month
                endOfMonth.plusMonths(3) // Get next 3 months
            );

            // Filter out CANCELED and NO_SHOW sessions from all data
            allSessions = allSessions.stream()
                .filter(s -> s.getStatus() != SessionStatus.CANCELED && s.getStatus() != SessionStatus.NO_SHOW)
                .collect(Collectors.toList());

            // Filter sessions
            List<Session> todaySessions = allSessions.stream()
                .filter(s -> s.getStartAt().toLocalDate().equals(today))
                .collect(Collectors.toList());

            allUpcomingSessions = allSessions.stream()
                .filter(s -> s.getStartAt().isAfter(now))
                .filter(s -> s.getStatus() == SessionStatus.SCHEDULED)
                .sorted((s1, s2) -> s1.getStartAt().compareTo(s2.getStartAt()))
                .collect(Collectors.toList());

            allRecentSessions = allSessions.stream()
                .filter(s -> s.getStartAt().isBefore(now))
                .sorted((s1, s2) -> s2.getStartAt().compareTo(s1.getStartAt()))
                .limit(20)
                .collect(Collectors.toList());

            List<Session> thisMonthSessions = allSessions.stream()
                .filter(s -> s.getStartAt().isAfter(startOfMonth) && s.getStartAt().isBefore(endOfMonth))
                .collect(Collectors.toList());

            BigDecimal monthlyEarnings = thisMonthSessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .map(Session::getSessionPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Update statistics
            todaySessionsText.setText(String.valueOf(todaySessions.size()));
            upcomingSessionsText.setText(String.valueOf(allUpcomingSessions.size()));
            thisMonthSessionsText.setText(String.valueOf(thisMonthSessions.size()));
            monthlyEarningsText.setText("$" + monthlyEarnings.toString());

            // Update welcome text
            welcomeText.setText("Welcome, " + currentCoach.getCoachName());

            // Apply initial filter (shows all data)
            filterSessions();

        } catch (SQLException e) {
            showAlert("Error", "Failed to load dashboard data: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        loadDashboardData();
    }

    @FXML
    private void handleLogout() {
        authService.logout();
        MainApp.switchScene("Login.fxml", "Login");
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}


