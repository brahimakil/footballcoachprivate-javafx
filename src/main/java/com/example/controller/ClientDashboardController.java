package com.example.controller;

import com.example.MainApp;
import com.example.model.Client;
import com.example.model.Coach;
import com.example.model.Session;
import com.example.model.SessionStatus;
import com.example.service.AuthService;
import com.example.service.CoachService;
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
import java.util.*;
import java.util.stream.Collectors;

public class ClientDashboardController implements Initializable {

    // Header
    @FXML private Text welcomeText;

    // Statistics
    @FXML private Text todaySessionsText;
    @FXML private Text upcomingSessionsText;
    @FXML private Text thisMonthSessionsText;
    @FXML private Text monthlySpentText;

    // Upcoming sessions table
    @FXML private TableView<Session> upcomingSessionsTable;
    @FXML private TableColumn<Session, String> upcomingDateCol;
    @FXML private TableColumn<Session, String> upcomingTimeCol;
    @FXML private TableColumn<Session, String> upcomingCoachCol;
    @FXML private TableColumn<Session, String> upcomingPriceCol;
    @FXML private TableColumn<Session, String> upcomingStatusCol;
    @FXML private TableColumn<Session, String> upcomingNotesCol;

    // Recent sessions table
    @FXML private TableView<Session> recentSessionsTable;
    @FXML private TableColumn<Session, String> recentDateCol;
    @FXML private TableColumn<Session, String> recentTimeCol;
    @FXML private TableColumn<Session, String> recentCoachCol;
    @FXML private TableColumn<Session, String> recentPriceCol;
    @FXML private TableColumn<Session, String> recentStatusCol;
    @FXML private TableColumn<Session, String> recentNotesCol;

    // Coaches table
    @FXML private TableView<CoachInfo> coachesTable;
    @FXML private TableColumn<CoachInfo, String> coachNameCol;
    @FXML private TableColumn<CoachInfo, String> coachSpecialtyCol;
    @FXML private TableColumn<CoachInfo, String> coachEmailCol;
    @FXML private TableColumn<CoachInfo, String> coachPhoneCol;
    @FXML private TableColumn<CoachInfo, Integer> totalSessionsCol;

    // Services
    private AuthService authService;
    private SessionService sessionService;
    private CoachService coachService;

    // Add these new FXML fields after the existing ones
    @FXML private TextField coachSearchField;
    @FXML private ComboBox<SessionStatus> statusFilterComboBox;

    // Add these lists to store all sessions for filtering
    private List<Session> allUpcomingSessions = new ArrayList<>();
    private List<Session> allRecentSessions = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        authService = new AuthService();
        sessionService = new SessionService();
        coachService = new CoachService();
        
        setupTables();
        setupSearchAndFilters();
        loadDashboardData();
        
        // Start the session status service
        SessionStatusService.getInstance();
    }

    private void setupWelcomeMessage() {
        Client currentClient = SessionManager.getInstance().getCurrentClient();
        if (currentClient != null) {
            welcomeText.setText("Welcome, " + currentClient.getClientName());
        }
    }

    private void setupTables() {
        // Setup upcoming sessions table
        setupSessionTable(upcomingSessionsTable, upcomingDateCol, upcomingTimeCol, 
                         upcomingCoachCol, upcomingPriceCol, upcomingStatusCol, upcomingNotesCol);

        // Setup recent sessions table
        setupSessionTable(recentSessionsTable, recentDateCol, recentTimeCol, 
                         recentCoachCol, recentPriceCol, recentStatusCol, recentNotesCol);

        // Setup coaches table
        coachNameCol.setCellValueFactory(new PropertyValueFactory<>("coachName"));
        coachSpecialtyCol.setCellValueFactory(new PropertyValueFactory<>("specialty"));
        coachEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        coachPhoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        totalSessionsCol.setCellValueFactory(new PropertyValueFactory<>("totalSessions"));
    }

    private void setupSessionTable(TableView<Session> table, 
                                 TableColumn<Session, String> dateCol,
                                 TableColumn<Session, String> timeCol,
                                 TableColumn<Session, String> coachCol,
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

        coachCol.setCellValueFactory(new PropertyValueFactory<>("coachName"));
        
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
        coachSearchField.textProperty().addListener((observable, oldValue, newValue) -> filterSessions());
        statusFilterComboBox.setOnAction(e -> filterSessions());
    }

    private void filterSessions() {
        String coachSearch = coachSearchField.getText().toLowerCase().trim();
        SessionStatus statusFilter = statusFilterComboBox.getValue();
        
        // Filter upcoming sessions - exclude CANCELED and NO_SHOW
        List<Session> filteredUpcoming = allUpcomingSessions.stream()
            .filter(session -> {
                // Only show COMPLETED and SCHEDULED sessions
                if (session.getStatus() == SessionStatus.CANCELED || 
                    session.getStatus() == SessionStatus.NO_SHOW) {
                    return false;
                }
                
                // Coach name filter
                boolean matchesCoach = coachSearch.isEmpty() || 
                    session.getCoachName().toLowerCase().contains(coachSearch);
                
                // Status filter
                boolean matchesStatus = statusFilter == null || 
                    session.getStatus() == statusFilter;
                
                return matchesCoach && matchesStatus;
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
                
                // Coach name filter
                boolean matchesCoach = coachSearch.isEmpty() || 
                    session.getCoachName().toLowerCase().contains(coachSearch);
                
                // Status filter
                boolean matchesStatus = statusFilter == null || 
                    session.getStatus() == statusFilter;
                
                return matchesCoach && matchesStatus;
            })
            .collect(Collectors.toList());
        
        // Update tables
        upcomingSessionsTable.setItems(FXCollections.observableArrayList(filteredUpcoming));
        recentSessionsTable.setItems(FXCollections.observableArrayList(filteredRecent));
    }

    @FXML
    private void handleClearFilters() {
        coachSearchField.clear();
        statusFilterComboBox.setValue(null);
        filterSessions();
    }

    private void loadDashboardData() {
        Client currentClient = SessionManager.getInstance().getCurrentClient();
        if (currentClient == null) {
            return;
        }

        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDate today = LocalDate.now();
            LocalDateTime startOfMonth = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime endOfMonth = now.plusMonths(1).withDayOfMonth(1).minusDays(1).withHour(23).withMinute(59).withSecond(59);

            // Get all sessions for this client
            List<Session> allSessions = sessionService.getSessionsByClient(
                currentClient.getClientId(), 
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

            BigDecimal monthlySpent = thisMonthSessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.COMPLETED)
                .map(Session::getSessionPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Update statistics
            todaySessionsText.setText(String.valueOf(todaySessions.size()));
            upcomingSessionsText.setText(String.valueOf(allUpcomingSessions.size()));
            thisMonthSessionsText.setText(String.valueOf(thisMonthSessions.size()));
            monthlySpentText.setText("$" + monthlySpent.toString());

            // Update welcome text
            welcomeText.setText("Welcome, " + currentClient.getClientName());

            // Apply initial filter (shows all data)
            filterSessions();

        } catch (SQLException e) {
            showAlert("Error", "Failed to load dashboard data: " + e.getMessage());
        }
    }

    private void loadCoachesInfo(List<Session> allSessions) {
        try {
            // Get unique coach IDs from sessions
            Set<Integer> coachIds = allSessions.stream()
                .map(Session::getCoachId)
                .collect(Collectors.toSet());

            List<CoachInfo> coachInfoList = new ArrayList<>();

            for (Integer coachId : coachIds) {
                Coach coach = coachService.getCoachById(coachId);
                if (coach != null) {
                    int totalSessions = (int) allSessions.stream()
                        .filter(s -> s.getCoachId() == coachId)
                        .count();

                    CoachInfo coachInfo = new CoachInfo(
                        coach.getCoachName(),
                        coach.getSpecialty(),
                        coach.getEmail(),
                        coach.getPhone(),
                        totalSessions
                    );
                    coachInfoList.add(coachInfo);
                }
            }

            coachesTable.setItems(FXCollections.observableArrayList(coachInfoList));

        } catch (SQLException e) {
            showAlert("Error", "Failed to load coaches information: " + e.getMessage());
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

    // Helper class for coach information display
    public static class CoachInfo {
        private String coachName;
        private String specialty;
        private String email;
        private String phone;
        private int totalSessions;

        public CoachInfo(String coachName, String specialty, String email, String phone, int totalSessions) {
            this.coachName = coachName;
            this.specialty = specialty;
            this.email = email;
            this.phone = phone;
            this.totalSessions = totalSessions;
        }

        // Getters
        public String getCoachName() { return coachName; }
        public String getSpecialty() { return specialty; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public int getTotalSessions() { return totalSessions; }
    }
}

