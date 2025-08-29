package com.example;

import com.example.service.SessionStatusService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class MainApp extends Application {
    
    private static Stage primaryStage;
    
    @Override
    public void start(Stage stage) {
        try {
            primaryStage = stage;
            
            // Initialize the auto status update service
            SessionStatusService.getInstance();
            
            // Load the login screen
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Login.fxml"));
            Scene scene = new Scene(loader.load());
            
            // Add CSS styling
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            
            stage.setTitle("Football Coaching System - Login");
            stage.setScene(scene);
            stage.setResizable(false);
            stage.centerOnScreen();
            
            // Add application icon (optional)
            // stage.getIcons().add(new Image(getClass().getResourceAsStream("/images/icon.png")));
            
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void stop() throws Exception {
        // Shutdown the status update service when application closes
        SessionStatusService.getInstance().shutdown();
        super.stop();
    }
    
    public static Stage getPrimaryStage() {
        return primaryStage;
    }
    
    public static void switchScene(String fxmlFile, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/fxml/" + fxmlFile));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(MainApp.class.getResource("/css/styles.css").toExternalForm());
            
            primaryStage.setScene(scene);
            primaryStage.setTitle("Football Coaching System - " + title);
            primaryStage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
