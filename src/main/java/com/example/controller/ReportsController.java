package com.example.controller;

import com.example.model.*;
import com.example.service.CoachService;
import com.example.service.ClientService;
import com.example.service.SessionService;
import com.example.util.SearchableComboBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.scene.Scene;
import javafx.geometry.Insets;

// PDF imports - use specific imports to avoid conflicts
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Clipboard;

public class ReportsController implements Initializable {

    // Filter controls
    @FXML private RadioButton coachReportRadio;
    @FXML private RadioButton clientReportRadio;
    @FXML private Label personLabel;
    @FXML private ComboBox<Object> personComboBox;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private Button generateReportButton;
    @FXML private Button exportReportButton;
    @FXML private Button openReportWindowButton;

    // Services
    private CoachService coachService;
    private ClientService clientService;
    private SessionService sessionService;

    // Data
    private List<Coach> coaches;
    private List<Client> clients;
    private ToggleGroup reportTypeGroup;
    private List<Session> currentReportSessions;
    private String currentReportTitle;
    
    // Searchable ComboBox
    private SearchableComboBox<Object> searchablePersonComboBox;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        coachService = new CoachService();
        clientService = new ClientService();
        sessionService = new SessionService();

        setupSearchableComboBox();
        setupReportTypeToggle();
        setupDatePickers();
        setupTables();
        loadData();
    }
    
    private void setupSearchableComboBox() {
        // Initialize searchable ComboBox with a function that handles both Coach and Client objects
        searchablePersonComboBox = new SearchableComboBox<>(personComboBox, obj -> {
            if (obj instanceof Coach) {
                return ((Coach) obj).getCoachName();
            } else if (obj instanceof Client) {
                return ((Client) obj).getClientName();
            }
            return obj.toString();
        });
    }

    private void setupReportTypeToggle() {
        reportTypeGroup = new ToggleGroup();
        coachReportRadio.setToggleGroup(reportTypeGroup);
        clientReportRadio.setToggleGroup(reportTypeGroup);

        reportTypeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            // Clear current selection first
            searchablePersonComboBox.clearSelection();
            
            if (newVal == coachReportRadio) {
                personLabel.setText("Select Coach:");
                searchablePersonComboBox.setPromptText("Type to search coaches...");
                loadCoaches();
            } else {
                personLabel.setText("Select Client:");
                searchablePersonComboBox.setPromptText("Type to search clients...");
                loadClients();
            }
        });
        
        // Load coaches by default
        coachReportRadio.setSelected(true);
        personLabel.setText("Select Coach:");
        searchablePersonComboBox.setPromptText("Type to search coaches...");
        loadCoaches();
    }

    private void setupDatePickers() {
        // Set default date range (last 3 months to now)
        toDatePicker.setValue(LocalDate.now());
        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
    }

    private void setupTables() {
        // Remove all the table setup code since tables are no longer on the main page
        // Tables will be created dynamically in the popup window
    }

    private void loadData() {
        try {
            coaches = coachService.getAllCoaches();
            clients = clientService.getAllClients();
        } catch (SQLException e) {
            showAlert("Error", "Failed to load data: " + e.getMessage());
        }
    }

    private void loadCoaches() {
        try {
            coaches = coachService.getAllCoaches();
            List<Object> coachList = new ArrayList<>(coaches);
            searchablePersonComboBox.setItems(coachList);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load coaches: " + e.getMessage());
        }
    }

    private void loadClients() {
        try {
            clients = clientService.getAllClients();
            List<Object> clientList = new ArrayList<>(clients);
            searchablePersonComboBox.setItems(clientList);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load clients: " + e.getMessage());
        }
    }

    @FXML
    private void handleGenerateAndShowReport() {
        Object selectedPerson = searchablePersonComboBox.getValue();
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (selectedPerson == null) {
            showAlert("Error", "Please select a person for the report.");
            return;
        }

        if (fromDate == null || toDate == null) {
            showAlert("Error", "Please select both from and to dates.");
            return;
        }

        if (fromDate.isAfter(toDate)) {
            showAlert("Error", "From date cannot be after to date.");
            return;
        }

        try {
            java.util.List<Session> sessions;
            String reportTitle;

            if (coachReportRadio.isSelected()) {
                if (!(selectedPerson instanceof Coach)) {
                    showAlert("Error", "Please select a valid coach.");
                    return;
                }
                Coach coach = (Coach) selectedPerson;
                sessions = sessionService.getSessionsByCoach(coach.getCoachId(), fromDate.atStartOfDay(), toDate.atTime(23, 59, 59));
                reportTitle = "Coach Report - " + coach.getCoachName();
            } else {
                if (!(selectedPerson instanceof Client)) {
                    showAlert("Error", "Please select a valid client.");
                    return;
                }
                Client client = (Client) selectedPerson;
                sessions = sessionService.getSessionsByClient(client.getClientId(), fromDate.atStartOfDay(), toDate.atTime(23, 59, 59));
                reportTitle = "Client Report - " + client.getClientName();
            }

            // Store current data
            currentReportSessions = sessions;
            currentReportTitle = reportTitle;

            // Automatically open in new window
            openReportWindow();
            
            // Show export button
            exportReportButton.setVisible(true);

        } catch (SQLException e) {
            showAlert("Error", "Failed to generate report: " + e.getMessage());
        }
    }

    // Update the openReportWindow method to auto-open:
    private void openReportWindow() {
        if (currentReportSessions == null) {
            showAlert("Error", "No report data available. Please generate a report first.");
            return;
        }

        try {
            // Create a new stage for the report window
            Stage reportStage = new Stage();
            reportStage.setTitle("Detailed Report - " + currentReportTitle);
            reportStage.initModality(Modality.NONE);
            
            // Create the content
            VBox content = createReportWindowContent();
            
            ScrollPane scrollPane = new ScrollPane(content);
            scrollPane.setFitToWidth(true);
            scrollPane.setPrefSize(1000, 700);
            
            Scene scene = new Scene(scrollPane);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            
            reportStage.setScene(scene);
            reportStage.show();
            
            // Bring window to front
            reportStage.toFront();
            reportStage.requestFocus();
            
        } catch (Exception e) {
            showAlert("Error", "Failed to open report window: " + e.getMessage());
        }
    }

    // Create the content for the report window
    private VBox createReportWindowContent() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(30));
        
        // Header
        Text title = new Text(currentReportTitle);
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        
        Text subtitle = new Text("Generated on: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        subtitle.setStyle("-fx-font-size: 14px; -fx-fill: #666;");
        
        // Statistics Section
        Text statsHeader = new Text("Summary Statistics");
        statsHeader.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-fill: #2c3e50;");
        
        VBox statsBox = new VBox(10);
        statsBox.setStyle("-fx-background-color: #f8f9fa; -fx-padding: 20; -fx-background-radius: 5;");
        
        statsBox.getChildren().addAll(
            new Label("Total Sessions: " + currentReportSessions.size()),
            new Label("Completed Sessions: " + currentReportSessions.stream().mapToLong(s -> s.getStatus().toString().equals("COMPLETED") ? 1 : 0).sum()),
            new Label("Total Earnings: $" + currentReportSessions.stream()
                .filter(Session::isBillable)
                .map(Session::getSessionPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)),
            new Label("Average Session Price: $" + (currentReportSessions.isEmpty() ? "0" : 
                currentReportSessions.stream()
                    .filter(Session::isBillable)
                    .map(Session::getSessionPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(Math.max(1, currentReportSessions.stream().mapToLong(s -> s.isBillable() ? 1 : 0).sum())), 2, RoundingMode.HALF_UP)))
        );
        
        // Sessions Details
        Text sessionsHeader = new Text("Session Details");
        sessionsHeader.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-fill: #2c3e50;");
        
        VBox sessionsBox = new VBox(5);
        for (Session session : currentReportSessions) {
            HBox sessionRow = new HBox(15);
            sessionRow.setStyle("-fx-background-color: white; -fx-padding: 10; -fx-background-radius: 3; -fx-border-color: #dee2e6; -fx-border-radius: 3;");
            
            sessionRow.getChildren().addAll(
                new Label(session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm"))),
                new Label("Coach: " + session.getCoachName()),
                new Label("Client: " + session.getClientName()),
                new Label("Price: $" + session.getSessionPrice()),
                new Label("Status: " + session.getStatus())
            );
            
            sessionsBox.getChildren().add(sessionRow);
        }
        
        // Copy Button
        Button copyButton = new Button("📋 Copy Report to Clipboard");
        copyButton.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20;");
        copyButton.setOnAction(e -> copyReportToClipboard());
        
        // Export Button
        Button exportButton = new Button("📄 Export to PDF");
        exportButton.setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20;");
        exportButton.setOnAction(e -> handleExportToPDF());
        
        HBox buttonBox = new HBox(10, copyButton, exportButton);
        
        content.getChildren().addAll(
            title, subtitle,
            new Separator(),
            statsHeader, statsBox,
            new Separator(),
            sessionsHeader, sessionsBox,
            new Separator(),
            buttonBox
        );
        
        return content;
    }

    // Add copy to clipboard functionality
    private void copyReportToClipboard() {
        StringBuilder reportText = new StringBuilder();
        reportText.append(currentReportTitle).append("\n");
        reportText.append("Generated on: ").append(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))).append("\n\n");
        
        reportText.append("SUMMARY STATISTICS:\n");
        reportText.append("Total Sessions: ").append(currentReportSessions.size()).append("\n");
        reportText.append("Completed Sessions: ").append(currentReportSessions.stream().mapToLong(s -> s.getStatus().toString().equals("COMPLETED") ? 1 : 0).sum()).append("\n");
        reportText.append("Total Earnings: $").append(currentReportSessions.stream()
            .filter(Session::isBillable)
            .map(Session::getSessionPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)).append("\n\n");
        
        reportText.append("SESSION DETAILS:\n");
        for (Session session : currentReportSessions) {
            reportText.append(String.format("%s | Coach: %s | Client: %s | Price: $%s | Status: %s\n",
                session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")),
                session.getCoachName(),
                session.getClientName(),
                session.getSessionPrice(),
                session.getStatus()
            ));
        }
        
        StringSelection stringSelection = new StringSelection(reportText.toString());
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(stringSelection, null);
        
        showAlert("Success", "Report copied to clipboard!");
    }

    // Generate monthly breakdown
    private void generateMonthlyBreakdown(List<Session> sessions) {
        Map<String, MonthlyReport> monthlyData = new TreeMap<>();

        for (Session session : sessions) {
            if (session.getStartAt() != null) {
                String monthKey = session.getStartAt().getYear() + "-" + 
                    String.format("%02d", session.getStartAt().getMonthValue());
                
                String monthDisplay = session.getStartAt().getMonth()
                    .getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + 
                    session.getStartAt().getYear();

                MonthlyReport report = monthlyData.getOrDefault(monthKey, 
                    new MonthlyReport(monthDisplay, 0, BigDecimal.ZERO));
                
                report.setSessionCount(report.getSessionCount() + 1);
                
                if (session.isBillable() && session.getSessionPrice() != null) {
                    report.setEarnings(report.getEarnings().add(session.getSessionPrice()));
                }
                
                monthlyData.put(monthKey, report);
            }
        }
    }

    @FXML
    private void handleExportToPDF() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Report as PDF");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf")
        );
        fileChooser.setInitialFileName("report_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf");

        File file = fileChooser.showSaveDialog(exportReportButton.getScene().getWindow());
        if (file != null) {
            try {
                generatePDF(file);
                showAlert("Success", "Report exported successfully to: " + file.getAbsolutePath());
            } catch (DocumentException | IOException e) {
                showAlert("Error", "Failed to export PDF: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void generatePDF(File file) throws DocumentException, IOException {
        // Create document
        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, new FileOutputStream(file));
        
        document.open();
        
        // Define fonts
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BaseColor.DARK_GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BaseColor.BLACK);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12, BaseColor.BLACK);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.DARK_GRAY);
        
        // Add title
        Paragraph title = new Paragraph("FOOTBALL COACHING REPORT", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(10);
        document.add(title);
        
        // Add report info
        Paragraph reportInfo = new Paragraph();
        reportInfo.add(new Phrase("Report: " + currentReportTitle + "\n", normalFont));
        reportInfo.add(new Phrase("Generated on: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")) + "\n", smallFont));
        reportInfo.add(new Phrase("Date Range: " + fromDatePicker.getValue().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + 
                                  " to " + toDatePicker.getValue().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")) + "\n", smallFont));
        reportInfo.setSpacingAfter(20);
        document.add(reportInfo);
        
        // Add summary statistics
        Paragraph statsHeader = new Paragraph("Summary Statistics", headerFont);
        statsHeader.setSpacingAfter(10);
        document.add(statsHeader);
        
        // Create statistics table
        PdfPTable statsTable = new PdfPTable(2);
        statsTable.setWidthPercentage(100);
        statsTable.setSpacingAfter(20);
        
        // Add statistics data
        addTableCell(statsTable, "Total Sessions:", normalFont, true);
        addTableCell(statsTable, String.valueOf(currentReportSessions.size()), normalFont, false);
        addTableCell(statsTable, "Completed Sessions:", normalFont, true);
        addTableCell(statsTable, String.valueOf(currentReportSessions.stream().filter(s -> s.getStatus() == SessionStatus.COMPLETED).count()), normalFont, false);
        addTableCell(statsTable, "Total Earnings:", normalFont, true);
        addTableCell(statsTable, "$" + currentReportSessions.stream()
            .filter(Session::isBillable)
            .map(Session::getSessionPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add).toString(), normalFont, false);
        addTableCell(statsTable, "Average Session Price:", normalFont, true);
        addTableCell(statsTable, "$" + currentReportSessions.stream()
            .filter(Session::isBillable)
            .map(Session::getSessionPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(Math.max(1, currentReportSessions.stream().mapToLong(s -> s.isBillable() ? 1 : 0).sum())), 2, RoundingMode.HALF_UP).toString(), normalFont, false);
        
        document.add(statsTable);
        
        // Add session details
        Paragraph sessionsHeader = new Paragraph("Session Details", headerFont);
        sessionsHeader.setSpacingAfter(10);
        document.add(sessionsHeader);
        
        // Create sessions table
        PdfPTable sessionsTable = new PdfPTable(6);
        sessionsTable.setWidthPercentage(100);
        float[] columnWidths = {15f, 12f, 25f, 25f, 12f, 11f};
        sessionsTable.setWidths(columnWidths);
        
        // Add table headers
        addTableHeader(sessionsTable, "Date", headerFont);
        addTableHeader(sessionsTable, "Time", headerFont);
        addTableHeader(sessionsTable, "Coach", headerFont);
        addTableHeader(sessionsTable, "Client", headerFont);
        addTableHeader(sessionsTable, "Price", headerFont);
        addTableHeader(sessionsTable, "Status", headerFont);
        
        // Add session data
        for (Session session : currentReportSessions) {
            addTableCell(sessionsTable, session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")), smallFont, false);
            addTableCell(sessionsTable, session.getStartAt().format(DateTimeFormatter.ofPattern("HH:mm")), smallFont, false);
            addTableCell(sessionsTable, session.getCoachName(), smallFont, false);
            addTableCell(sessionsTable, session.getClientName(), smallFont, false);
            addTableCell(sessionsTable, "$" + session.getSessionPrice().toString(), smallFont, false);
            addTableCell(sessionsTable, session.getStatus().toString(), smallFont, false);
        }
        
        document.add(sessionsTable);
        
        // Add footer
        document.add(new Paragraph("\n"));
        Paragraph footer = new Paragraph("Report generated by Football Coaching Management System", smallFont);
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);
        
        document.close();
    }

    // Helper methods for PDF table creation
    private void addTableHeader(PdfPTable table, String headerTitle, Font font) {
        PdfPCell header = new PdfPCell();
        header.setBackgroundColor(BaseColor.LIGHT_GRAY);
        header.setBorderWidth(1);
        header.setPhrase(new Phrase(headerTitle, font));
        header.setHorizontalAlignment(Element.ALIGN_CENTER);
        header.setPadding(5);
        table.addCell(header);
    }

    private void addTableCell(PdfPTable table, String text, Font font, boolean isBold) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderWidth(1);
        cell.setPhrase(new Phrase(text, isBold ? FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BaseColor.BLACK) : font));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setPadding(5);
        table.addCell(cell);
    }

    @FXML
    private void handleOpenReportWindow() {
        // This method is no longer needed as reports auto-open
    }

    private void clearResults() {
        // This method is no longer needed as reports auto-open
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Helper class for monthly breakdown
    public static class MonthlyReport {
        private String month;
        private int sessionCount;
        private BigDecimal earnings;

        public MonthlyReport(String month, int sessionCount, BigDecimal earnings) {
            this.month = month;
            this.sessionCount = sessionCount;
            this.earnings = earnings;
        }

        // Getters and setters
        public String getMonth() { return month; }
        public void setMonth(String month) { this.month = month; }

        public int getSessionCount() { return sessionCount; }
        public void setSessionCount(int sessionCount) { this.sessionCount = sessionCount; }

        public BigDecimal getEarnings() { return earnings; }
        public void setEarnings(BigDecimal earnings) { this.earnings = earnings; }
    }
}

