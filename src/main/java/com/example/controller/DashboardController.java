package com.example.controller;

import com.example.MainApp;
import com.example.model.Session;
import com.example.service.AuthService;
import com.example.service.CoachService;
import com.example.service.ClientService;
import com.example.service.SessionService;
import com.example.util.SessionManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ScrollPane;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class DashboardController implements Initializable {

    // Sidebar buttons
    @FXML private Button dashboardBtn;
    @FXML private Button coachesBtn;
    @FXML private Button clientsBtn;
    @FXML private Button sessionsBtn;
    @FXML private Button reportsBtn;
    @FXML private Button aiHelperBtn;
    @FXML private Button adminsBtn;
    @FXML private Label currentUserLabel;

    // Content area
    @FXML private StackPane contentArea;
    @FXML private Node dashboardContent;

    // Dashboard statistics
    @FXML private Text totalCoachesLabel;
    @FXML private Text totalClientsLabel;
    @FXML private Text totalSessionsLabel;
    @FXML private Text totalRevenueLabel;

    // Recent sessions table
    @FXML private TableView<Session> recentSessionsTable;
    @FXML private TableColumn<Session, String> sessionDateCol;
    @FXML private TableColumn<Session, String> sessionTimeCol;
    @FXML private TableColumn<Session, String> sessionCoachCol;
    @FXML private TableColumn<Session, String> sessionClientCol;
    @FXML private TableColumn<Session, String> sessionPriceCol;
    @FXML private TableColumn<Session, String> sessionStatusCol;

    // Charts
    @FXML private PieChart sessionStatusPieChart;
    @FXML private BarChart<String, Number> monthlyRevenueBarChart;
    @FXML private CategoryAxis monthAxis;
    @FXML private NumberAxis revenueAxis;

    // Services
    private AuthService authService;
    private CoachService coachService;
    private ClientService clientService;
    private SessionService sessionService;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        authService = new AuthService();
        coachService = new CoachService();
        clientService = new ClientService();
        sessionService = new SessionService();

        setupCurrentUser();
        setupRecentSessionsTable();
        loadDashboardData();
        
        // Set dashboard as active by default
        setActiveButton(dashboardBtn);
    }

    private void setupCurrentUser() {
        if (SessionManager.getInstance().getCurrentAdmin() != null) {
            currentUserLabel.setText("Logged in as: " + 
                SessionManager.getInstance().getCurrentAdmin().getFullName());
        }
    }

    private void setupRecentSessionsTable() {
        sessionDateCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });

        sessionTimeCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStartAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStartAt().format(DateTimeFormatter.ofPattern("HH:mm"))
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
            return new javafx.beans.property.SimpleStringProperty("$0.00");
        });

        sessionStatusCol.setCellValueFactory(cellData -> {
            if (cellData.getValue().getStatus() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getStatus().toString()
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });
    }

    private void loadDashboardData() {
        try {
            // Load statistics
            int totalCoaches = coachService.getAllCoaches().size();
            int totalClients = clientService.getAllClients().size();
            
            LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime now = LocalDateTime.now();
            
            List<Session> thisMonthSessions = sessionService.getAllSessions().stream()
                .filter(s -> s.getStartAt().isAfter(startOfMonth) && s.getStartAt().isBefore(now))
                .toList();
            
            BigDecimal totalRevenue = thisMonthSessions.stream()
                .filter(s -> s.isBillable() && s.getSessionPrice() != null)
                .map(Session::getSessionPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Update UI
            totalCoachesLabel.setText(String.valueOf(totalCoaches));
            totalClientsLabel.setText(String.valueOf(totalClients));
            totalSessionsLabel.setText(String.valueOf(thisMonthSessions.size()));
            totalRevenueLabel.setText("$" + totalRevenue.toString());

            // Load charts
            loadSessionStatusPieChart();
            loadMonthlyRevenueBarChart();

            // Load recent sessions (last 15)
            List<Session> recentSessions = sessionService.getAllSessions().stream()
                .sorted((s1, s2) -> s2.getStartAt().compareTo(s1.getStartAt()))
                .limit(15)
                .toList();
            
            recentSessionsTable.setItems(FXCollections.observableArrayList(recentSessions));

        } catch (SQLException e) {
            showAlert("Error", "Failed to load dashboard data: " + e.getMessage());
        }
    }

    private void loadSessionStatusPieChart() {
        try {
            List<Session> allSessions = sessionService.getAllSessions();
            
            // Count sessions by status
            Map<String, Long> statusCounts = allSessions.stream()
                .collect(Collectors.groupingBy(
                    session -> session.getStatus().toString(),
                    Collectors.counting()
                ));
            
            // Create pie chart data
            ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();
            statusCounts.forEach((status, count) -> {
                pieChartData.add(new PieChart.Data(status + " (" + count + ")", count));
            });
            
            sessionStatusPieChart.setData(pieChartData);
            sessionStatusPieChart.setTitle("Session Status Distribution");
            sessionStatusPieChart.setLegendVisible(true);
            
            // Apply custom colors to pie chart slices and legend
            Platform.runLater(() -> {
                for (PieChart.Data data : sessionStatusPieChart.getData()) {
                    String status = data.getName().split(" \\(")[0]; // Extract status name before count
                    Node node = data.getNode();
                    String color = "";
                    
                    switch (status.toUpperCase()) {
                        case "COMPLETED":
                            color = "#27ae60"; // Green
                            break;
                        case "SCHEDULED":
                            color = "#f39c12"; // Orange
                            break;
                        case "CANCELED":
                        case "CANCELLED":
                            color = "#e74c3c"; // Red
                            break;
                        case "NO SHOW":
                            color = "#95a5a6"; // Gray
                            break;
                        default:
                            color = "#bdc3c7"; // Light gray
                            break;
                    }
                    
                    node.setStyle("-fx-pie-color: " + color + ";");
                }
                
                // Update legend colors
                for (Node legendItem : sessionStatusPieChart.lookupAll(".chart-legend-item")) {
                    if (legendItem instanceof Label) {
                        Label label = (Label) legendItem;
                        String text = label.getText();
                        String status = text.split(" \\(")[0]; // Extract status name
                        String color = "";
                        
                        switch (status.toUpperCase()) {
                            case "COMPLETED":
                                color = "#27ae60"; // Green
                                break;
                            case "SCHEDULED":
                                color = "#f39c12"; // Orange
                                break;
                            case "CANCELED":
                            case "CANCELLED":
                                color = "#e74c3c"; // Red
                                break;
                            case "NO SHOW":
                                color = "#95a5a6"; // Gray
                                break;
                            default:
                                color = "#bdc3c7"; // Light gray
                                break;
                        }
                        
                        // Find the legend symbol (the colored circle)
                        Node symbol = label.getGraphic();
                        if (symbol != null) {
                            symbol.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 6px;");
                        }
                    }
                }
            });
            
        } catch (SQLException e) {
            showAlert("Error", "Failed to load pie chart data: " + e.getMessage());
        }
    }

    private void loadMonthlyRevenueBarChart() {
        try {
            List<Session> allSessions = sessionService.getAllSessions();
            
            // Get data for last 6 months
            Map<YearMonth, BigDecimal> monthlyRevenue = allSessions.stream()
                .filter(s -> s.isBillable() && s.getSessionPrice() != null)
                .filter(s -> s.getStartAt().isAfter(LocalDateTime.now().minusMonths(6)))
                .collect(Collectors.groupingBy(
                    session -> YearMonth.from(session.getStartAt()),
                    Collectors.reducing(BigDecimal.ZERO, Session::getSessionPrice, BigDecimal::add)
                ));
            
            // Create bar chart series
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Revenue");
            
            // Sort months and add data
            monthlyRevenue.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    String monthName = entry.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + 
                                      " " + entry.getKey().getYear();
                    series.getData().add(new XYChart.Data<>(monthName, entry.getValue()));
                });
            
            monthlyRevenueBarChart.getData().clear();
            monthlyRevenueBarChart.getData().add(series);
            monthlyRevenueBarChart.setTitle("Monthly Revenue Trend");
            monthlyRevenueBarChart.setLegendVisible(true);
            
            // Configure axes
            revenueAxis.setLabel("Revenue ($)");
            monthAxis.setLabel("Month");
            
            // Apply custom colors to bar chart
            Platform.runLater(() -> {
                // Style the bars with a nice blue-green gradient
                for (XYChart.Data<String, Number> data : series.getData()) {
                    Node node = data.getNode();
                    if (node != null) {
                        node.setStyle("-fx-bar-fill: linear-gradient(to bottom, #3498db, #2980b9);");
                    }
                }
                
                // Update legend color for revenue series
                for (Node legendItem : monthlyRevenueBarChart.lookupAll(".chart-legend-item")) {
                    if (legendItem instanceof Label) {
                        Label label = (Label) legendItem;
                        if ("Revenue".equals(label.getText())) {
                            Node symbol = label.getGraphic();
                            if (symbol != null) {
                                symbol.setStyle("-fx-background-color: linear-gradient(to bottom, #3498db, #2980b9); -fx-background-radius: 3px;");
                            }
                        }
                    }
                }
            });
            
        } catch (SQLException e) {
            showAlert("Error", "Failed to load bar chart data: " + e.getMessage());
        }
    }

    // Navigation methods
    @FXML
    private void showDashboard() {
        setActiveButton(dashboardBtn);
        
        // Restore dashboard content with ScrollPane wrapper
        contentArea.getChildren().clear();
        
        // Create ScrollPane wrapper for dashboard content
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("dashboard-scroll");
        scrollPane.setContent(dashboardContent);
        
        contentArea.getChildren().add(scrollPane);
        
        loadDashboardData();
    }

    @FXML
    private void showCoaches() {
        setActiveButton(coachesBtn);
        loadContent("CoachManagement.fxml");
    }

    @FXML
    private void showClients() {
        setActiveButton(clientsBtn);
        loadContent("ClientManagement.fxml");
    }

    @FXML
    private void showSessions() {
        setActiveButton(sessionsBtn);
        loadContent("SessionManagement.fxml");
    }

    @FXML
    private void showReports() {
        setActiveButton(reportsBtn);
        loadContent("Reports.fxml");
    }

    @FXML
    private void showAIHelper() {
        setActiveButton(aiHelperBtn);
        loadContent("AIHelper.fxml");
    }

    @FXML
    private void showAdmins() {
        setActiveButton(adminsBtn);
        loadContent("AdminManagement.fxml");
    }

    @FXML
    private void handleLogout() {
        authService.logout();
        MainApp.switchScene("Login.fxml", "Login");
    }

    private void setActiveButton(Button activeButton) {
        // Remove active class from all buttons
        dashboardBtn.getStyleClass().remove("active");
        coachesBtn.getStyleClass().remove("active");
        clientsBtn.getStyleClass().remove("active");
        sessionsBtn.getStyleClass().remove("active");
        reportsBtn.getStyleClass().remove("active");
        aiHelperBtn.getStyleClass().remove("active");
        adminsBtn.getStyleClass().remove("active");

        // Add active class to the selected button
        activeButton.getStyleClass().add("active");
    }

    private void loadContent(String fxmlFile) {
        try {
            // Try different resource loading approaches
            URL fxmlUrl = getClass().getResource("/fxml/" + fxmlFile);
            if (fxmlUrl == null) {
                // Fallback approach
                fxmlUrl = DashboardController.class.getClassLoader().getResource("fxml/" + fxmlFile);
            }
            if (fxmlUrl == null) {
                throw new IOException("FXML file not found: " + fxmlFile);
            }
            
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Node content = loader.load();
            
            contentArea.getChildren().clear();
            contentArea.getChildren().add(content);
        } catch (IOException e) {
            showAlert("Error", "Failed to load content: " + e.getMessage());
            e.printStackTrace(); // This will help us see the full error
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
