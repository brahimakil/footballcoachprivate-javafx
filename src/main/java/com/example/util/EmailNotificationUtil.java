package com.example.util;

import com.example.model.Session;
import com.example.model.Coach;
import com.example.model.Client;
import com.example.service.CoachService;
import com.example.service.ClientService;

import java.awt.Desktop;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.nio.charset.StandardCharsets;

public class EmailNotificationUtil {
    
    private static final CoachService coachService = new CoachService();
    private static final ClientService clientService = new ClientService();
    
    public static void notifyClient(Session session) throws SQLException {
        Client client = clientService.getClientById(session.getClientId());
        Coach coach = coachService.getCoachById(session.getCoachId());
        
        if (client == null || client.getEmail() == null || client.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Client email not found or empty");
        }
        
        String subject = "Football Coaching Session Scheduled";
        String body = createClientEmailBody(session, client, coach);
        
        openGmail(client.getEmail(), subject, body);
    }
    
    public static void notifyCoach(Session session) throws SQLException {
        Coach coach = coachService.getCoachById(session.getCoachId());
        Client client = clientService.getClientById(session.getClientId());
        
        if (coach == null || coach.getEmail() == null || coach.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Coach email not found or empty");
        }
        
        String subject = "Football Coaching Session Scheduled";
        String body = createCoachEmailBody(session, coach, client);
        
        openGmail(coach.getEmail(), subject, body);
    }
    
    private static String createClientEmailBody(Session session, Client client, Coach coach) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
        
        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(client.getClientName()).append(",\n\n");
        body.append("This is to confirm your upcoming football coaching session:\n\n");
        body.append("📅 Date: ").append(session.getStartAt().format(dateFormatter)).append("\n");
        body.append("⏰ Time: ").append(session.getStartAt().format(timeFormatter))
            .append(" - ").append(session.getEndAt().format(timeFormatter)).append("\n");
        body.append("👨‍🏫 Coach: ").append(coach != null ? coach.getCoachName() : "N/A").append("\n");
        body.append("💰 Session Price: $").append(session.getSessionPrice()).append("\n");
        body.append("📍 Status: ").append(session.getStatus()).append("\n\n");
        
        if (session.getNotes() != null && !session.getNotes().trim().isEmpty()) {
            body.append("📝 Notes: ").append(session.getNotes()).append("\n\n");
        }
        
        body.append("Please make sure to arrive 10 minutes early and bring appropriate sports attire.\n\n");
        body.append("If you need to reschedule or cancel, please contact us as soon as possible.\n\n");
        body.append("Best regards,\n");
        body.append("Football Coaching Team");
        
        return body.toString();
    }
    
    private static String createCoachEmailBody(Session session, Coach coach, Client client) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");
        
        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(coach.getCoachName()).append(",\n\n");
        body.append("You have a scheduled football coaching session:\n\n");
        body.append("📅 Date: ").append(session.getStartAt().format(dateFormatter)).append("\n");
        body.append("⏰ Time: ").append(session.getStartAt().format(timeFormatter))
            .append(" - ").append(session.getEndAt().format(timeFormatter)).append("\n");
        body.append("👤 Client: ").append(client != null ? client.getClientName() : "N/A").append("\n");
        body.append("💰 Session Fee: $").append(session.getSessionPrice()).append("\n");
        body.append("📍 Status: ").append(session.getStatus()).append("\n\n");
        
        if (session.getNotes() != null && !session.getNotes().trim().isEmpty()) {
            body.append("📝 Session Notes: ").append(session.getNotes()).append("\n\n");
        }
        
        body.append("Please prepare accordingly and ensure you arrive on time.\n\n");
        body.append("Client contact information:\n");
        if (client != null && client.getPhone() != null) {
            body.append("📞 Phone: ").append(client.getPhone()).append("\n");
        }
        if (client != null && client.getEmail() != null) {
            body.append("📧 Email: ").append(client.getEmail()).append("\n");
        }
        
        body.append("\nBest regards,\n");
        body.append("Football Coaching Management");
        
        return body.toString();
    }
    
    private static void openGmail(String to, String subject, String body) {
        try {
            String encodedTo = URLEncoder.encode(to, StandardCharsets.UTF_8.toString());
            String encodedSubject = URLEncoder.encode(subject, StandardCharsets.UTF_8.toString());
            String encodedBody = URLEncoder.encode(body, StandardCharsets.UTF_8.toString());
            
            String gmailUrl = String.format(
                "https://mail.google.com/mail/?view=cm&fs=1&to=%s&su=%s&body=%s",
                encodedTo, encodedSubject, encodedBody
            );
            
            if (Desktop.isDesktopSupported()) {
                Desktop desktop = Desktop.getDesktop();
                if (desktop.isSupported(Desktop.Action.BROWSE)) {
                    desktop.browse(URI.create(gmailUrl));
                } else {
                    throw new UnsupportedOperationException("Browser not supported");
                }
            } else {
                throw new UnsupportedOperationException("Desktop not supported");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to open Gmail: " + e.getMessage(), e);
        }
    }
}
