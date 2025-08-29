package com.example.controller;

import com.example.util.AIHelperUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class AIHelperController implements Initializable {

    @FXML private TextArea chatArea;
    @FXML private TextField messageField;
    @FXML private Button sendButton;
    @FXML private Button clearButton;
    @FXML private ProgressIndicator loadingIndicator;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupChatArea();
        setupMessageField();
        addWelcomeMessage();
    }

    private void setupChatArea() {
        chatArea.setEditable(false);
        chatArea.setWrapText(true);
        chatArea.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 12px;");
    }

    private void setupMessageField() {
        messageField.setOnAction(e -> handleSendMessage());
        
        // Enable/disable send button based on text input
        messageField.textProperty().addListener((obs, oldVal, newVal) -> {
            sendButton.setDisable(newVal == null || newVal.trim().isEmpty());
        });
        
        sendButton.setDisable(true); // Initially disabled
    }

    private void addWelcomeMessage() {
        String welcomeMessage = String.format("""
            🤖 AI Helper - Football Coaching Assistant
            Current Time: %s
            
            Welcome! I can help you manage your football coaching sessions. Here's what I can do:
            
            📅 Session Management:
            • "What sessions do I have today?"
            • "Show me sessions for tomorrow"
            • "Get sessions for client Mohammad"
            • "Show me all sessions for coach Ahmed"
            
            ✏️ Session Updates:
            • "Set session #123 to completed"
            • "Cancel session #456"
            • "Mark session #789 as no-show"
            
            🔍 Search & Information:
            • "List all clients"
            • "Find coaches named Ahmad"
            • "Show me cancelled sessions"
            
            Just type your question naturally and I'll help you! 😊
            
            """, LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a")));
        
        appendToChat("AI Assistant", welcomeMessage, true);
    }

    @FXML
    private void handleSendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty()) return;

        // Add user message to chat
        appendToChat("You", message, false);
        
        // Clear input field
        messageField.clear();
        
        // Show loading indicator
        loadingIndicator.setVisible(true);
        sendButton.setDisable(true);

        // Process message in background thread
        Task<String> task = new Task<String>() {
            @Override
            protected String call() throws Exception {
                return AIHelperUtil.processUserQuery(message);
            }
        };

        task.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                String response = task.getValue();
                appendToChat("AI Assistant", response, true);
                loadingIndicator.setVisible(false);
                sendButton.setDisable(false);
                messageField.requestFocus();
            });
        });

        task.setOnFailed(e -> {
            Platform.runLater(() -> {
                Throwable exception = task.getException();
                appendToChat("AI Assistant", "Sorry, I encountered an error: " + 
                    (exception != null ? exception.getMessage() : "Unknown error"), true);
                loadingIndicator.setVisible(false);
                sendButton.setDisable(false);
                messageField.requestFocus();
            });
        });

        // Run task in background thread
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void handleClearChat() {
        chatArea.clear();
        addWelcomeMessage();
    }

    private void appendToChat(String sender, String message, boolean isAI) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
        String prefix = isAI ? "🤖 " : "👤 ";
        String formattedMessage = String.format("[%s] %s%s:\n%s\n\n", 
            timestamp, prefix, sender, message);
        
        Platform.runLater(() -> {
            chatArea.appendText(formattedMessage);
            chatArea.setScrollTop(Double.MAX_VALUE); // Scroll to bottom
        });
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
