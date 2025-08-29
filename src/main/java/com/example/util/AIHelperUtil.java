package com.example.util;

import com.example.model.*;
import com.example.service.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class AIHelperUtil {
    
    private static final String GEMINI_API_KEY = "AIzaSyCENZOruE3alSIHFnXGuxMvbT1ib-d-nTg";
    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent";
    
    private static final SessionService sessionService = new SessionService();
    private static final CoachService coachService = new CoachService();
    private static final ClientService clientService = new ClientService();
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final HttpClient httpClient = HttpClient.newHttpClient();
    
    // Temporary memory for conversation context
    private static final Map<String, Object> conversationMemory = new HashMap<>();
    private static final List<String> recentSessions = new ArrayList<>();

    public static String processUserQuery(String userMessage) {
        try {
            // Get current context
            String currentContext = getCurrentContext();
            
            // Get available functions
            String availableFunctions = getAvailableFunctions();
            
            // Get conversation memory context
            String memoryContext = getMemoryContext();
            
            // Create enhanced prompt for Gemini
            String enhancedPrompt = createEnhancedPrompt(userMessage, currentContext, availableFunctions, memoryContext);
            
            // Call Gemini API
            String geminiResponse = callGeminiAPI(enhancedPrompt);
            
            // Process the response and execute any functions if needed
            String finalResponse = processGeminiResponse(geminiResponse, userMessage);
            
            // Update memory based on the interaction
            updateMemory(userMessage, finalResponse);
            
            return finalResponse;
            
        } catch (Exception e) {
            return "Error processing your request: " + e.getMessage();
        }
    }
    
    private static String getMemoryContext() {
        StringBuilder memory = new StringBuilder();
        memory.append("Conversation Memory:\n");
        
        if (!recentSessions.isEmpty()) {
            memory.append("Recent Sessions Mentioned:\n");
            for (String sessionInfo : recentSessions) {
                memory.append("- ").append(sessionInfo).append("\n");
            }
        }
        
        if (!conversationMemory.isEmpty()) {
            memory.append("Stored Context:\n");
            for (Map.Entry<String, Object> entry : conversationMemory.entrySet()) {
                memory.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
            }
        }
        
        return memory.toString();
    }
    
    private static void updateMemory(String userMessage, String response) {
        // Store session IDs mentioned in responses
        if (response.contains("Session #")) {
            String[] lines = response.split("\n");
            for (String line : lines) {
                if (line.contains("Session #") && line.contains(":")) {
                    // Extract and store session info
                    if (!recentSessions.contains(line.trim())) {
                        recentSessions.add(line.trim());
                        // Keep only last 10 sessions in memory
                        if (recentSessions.size() > 10) {
                            recentSessions.remove(0);
                        }
                    }
                }
            }
        }
        
        // Store pending actions
        if (userMessage.toLowerCase().contains("set") && userMessage.toLowerCase().contains("completed")) {
            conversationMemory.put("pending_action", "set_completed");
        } else if (userMessage.toLowerCase().contains("set") && userMessage.toLowerCase().contains("canceled")) {
            conversationMemory.put("pending_action", "set_canceled");
        } else if (userMessage.toLowerCase().contains("set") && userMessage.toLowerCase().contains("scheduled")) {
            conversationMemory.put("pending_action", "set_scheduled");
        }
        
        // Clear old memory if it gets too large
        if (conversationMemory.size() > 20) {
            conversationMemory.clear();
        }
    }
    
    private static String getCurrentContext() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a");
        
        StringBuilder context = new StringBuilder();
        context.append("Current Date and Time: ").append(now.format(formatter)).append("\n");
        
        try {
            // Get today's sessions
            List<Session> todaySessions = getTodaysSessions();
            context.append("Today's Sessions (").append(todaySessions.size()).append(" total):\n");
            
            if (todaySessions.isEmpty()) {
                context.append("- No sessions scheduled for today\n");
            } else {
                for (Session session : todaySessions) {
                    String sessionInfo = String.format("Session #%d: %s with %s at %s (Status: %s, Price: $%s)",
                        session.getSessionId(),
                        session.getCoachName(),
                        session.getClientName(),
                        session.getStartAt().format(DateTimeFormatter.ofPattern("hh:mm a")),
                        session.getStatus(),
                        session.getSessionPrice()
                    );
                    context.append("- ").append(sessionInfo).append("\n");
                    
                    // Store in recent sessions for memory
                    if (!recentSessions.contains(sessionInfo)) {
                        recentSessions.add(sessionInfo);
                    }
                }
            }
            
            // Get session statistics
            List<Session> allSessions = sessionService.getAllSessions();
            long scheduledCount = allSessions.stream().filter(s -> s.getStatus() == SessionStatus.SCHEDULED).count();
            long completedCount = allSessions.stream().filter(s -> s.getStatus() == SessionStatus.COMPLETED).count();
            long canceledCount = allSessions.stream().filter(s -> s.getStatus() == SessionStatus.CANCELED).count();
            long noShowCount = allSessions.stream().filter(s -> s.getStatus() == SessionStatus.NO_SHOW).count();
            
            context.append(String.format("\nSession Statistics:\n- Scheduled: %d\n- Completed: %d\n- Canceled: %d\n- No Show: %d\n", 
                scheduledCount, completedCount, canceledCount, noShowCount));
            
        } catch (SQLException e) {
            context.append("Error loading session data: ").append(e.getMessage()).append("\n");
        }
        
        return context.toString();
    }
    
    private static String getAvailableFunctions() {
        return """
            Available Functions:
            1. GET_SESSIONS_BY_DATE(date) - Get sessions for a specific date (format: yyyy-MM-dd)
            2. GET_SESSIONS_BY_CLIENT(clientName) - Get sessions for a specific client
            3. GET_SESSIONS_BY_COACH(coachName) - Get sessions for a specific coach
            4. UPDATE_SESSION_STATUS(sessionId, newStatus) - Update session status (SCHEDULED, COMPLETED, CANCELED, NO_SHOW)
            5. RESCHEDULE_SESSION(sessionId, newDate, newTime) - Reschedule a session
            6. GET_ALL_CLIENTS() - Get list of all clients
            7. GET_ALL_COACHES() - Get list of all coaches
            8. SEARCH_CLIENTS(partialName) - Search for clients by partial name
            9. SEARCH_COACHES(partialName) - Search for coaches by partial name
            10. EXTRACT_SESSION_ID(sessionDescription) - Extract session ID from description
            
            When you need to execute a function, respond with: EXECUTE_FUNCTION: functionName(parameters)
            """;
    }
    
    private static String createEnhancedPrompt(String userMessage, String context, String functions, String memory) {
        return String.format("""
            You are an AI assistant for a Football Coaching Management System. You help manage sessions, coaches, and clients.
            
            %s
            
            %s
            
            %s
            
            User Query: %s
            
            Instructions:
            - You have access to conversation memory - use it to understand context from previous messages
            - If the user refers to "this session" or "that session", look in the conversation memory for recently mentioned sessions
            - When you find sessions, store their IDs and details in your response for future reference
            - If the user wants to update a session that was mentioned before, extract the session ID from memory
            - For session descriptions like "Session #2: brhim with client 1 at 07:15 AM", extract the ID (2) and use it
            - If the user asks to set a session status but doesn't provide an ID, look for recently mentioned sessions with matching details
            - Be proactive - if you can identify which session the user is referring to from context, go ahead and execute the action
            - If there's ambiguity, ask for clarification but also suggest the most likely option
            
            When you identify a session to modify, use: EXECUTE_FUNCTION: UPDATE_SESSION_STATUS(sessionId, newStatus)
            
            Respond naturally and helpfully:
            """, context, memory, functions, userMessage);
    }
    
    private static String callGeminiAPI(String prompt) throws IOException, InterruptedException {
        ObjectNode requestBody = objectMapper.createObjectNode();
        ObjectNode content = objectMapper.createObjectNode();
        ObjectNode part = objectMapper.createObjectNode();
        
        part.put("text", prompt);
        content.set("parts", objectMapper.createArrayNode().add(part));
        requestBody.set("contents", objectMapper.createArrayNode().add(content));
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(GEMINI_URL))
            .header("Content-Type", "application/json")
            .header("X-goog-api-key", GEMINI_API_KEY)
            .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
            .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new IOException("API call failed with status: " + response.statusCode() + ", body: " + response.body());
        }
        
        JsonNode responseJson = objectMapper.readTree(response.body());
        return responseJson.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
    }
    
    private static String processGeminiResponse(String geminiResponse, String originalQuery) {
        // Check if Gemini wants to execute a function
        if (geminiResponse.contains("EXECUTE_FUNCTION:")) {
            String[] lines = geminiResponse.split("\n");
            StringBuilder result = new StringBuilder();
            
            for (String line : lines) {
                if (line.trim().startsWith("EXECUTE_FUNCTION:")) {
                    String functionCall = line.substring(line.indexOf(":") + 1).trim();
                    String functionResult = executeFunction(functionCall);
                    result.append("✅ ").append(functionResult).append("\n\n");
                } else {
                    result.append(line).append("\n");
                }
            }
            
            return result.toString();
        }
        
        // If no function execution, check if we can auto-identify and execute based on memory
        return tryAutoExecuteFromMemory(geminiResponse, originalQuery);
    }
    
    private static String tryAutoExecuteFromMemory(String geminiResponse, String originalQuery) {
        // Try to extract session ID from user query if they mentioned "Session #X"
        if (originalQuery.matches(".*[Ss]ession #(\\d+).*")) {
            String sessionId = originalQuery.replaceAll(".*[Ss]ession #(\\d+).*", "$1");
            
            if (originalQuery.toLowerCase().contains("completed")) {
                String result = executeFunction("UPDATE_SESSION_STATUS(" + sessionId + ", COMPLETED)");
                return geminiResponse + "\n\n✅ " + result;
            } else if (originalQuery.toLowerCase().contains("canceled")) {
                String result = executeFunction("UPDATE_SESSION_STATUS(" + sessionId + ", CANCELED)");
                return geminiResponse + "\n\n✅ " + result;
            } else if (originalQuery.toLowerCase().contains("scheduled")) {
                String result = executeFunction("UPDATE_SESSION_STATUS(" + sessionId + ", SCHEDULED)");
                return geminiResponse + "\n\n✅ " + result;
            }
        }
        
        return geminiResponse;
    }
    
    private static String executeFunction(String functionCall) {
        try {
            if (functionCall.startsWith("GET_SESSIONS_BY_DATE(")) {
                String date = extractParameter(functionCall);
                return getSessionsByDate(date);
            } else if (functionCall.startsWith("GET_SESSIONS_BY_CLIENT(")) {
                String clientName = extractParameter(functionCall);
                return getSessionsByClient(clientName);
            } else if (functionCall.startsWith("GET_SESSIONS_BY_COACH(")) {
                String coachName = extractParameter(functionCall);
                return getSessionsByCoach(coachName);
            } else if (functionCall.startsWith("UPDATE_SESSION_STATUS(")) {
                String params = extractParameter(functionCall);
                return updateSessionStatus(params);
            } else if (functionCall.startsWith("GET_ALL_CLIENTS()")) {
                return getAllClients();
            } else if (functionCall.startsWith("GET_ALL_COACHES()")) {
                return getAllCoaches();
            } else if (functionCall.startsWith("SEARCH_CLIENTS(")) {
                String name = extractParameter(functionCall);
                return searchClients(name);
            } else if (functionCall.startsWith("SEARCH_COACHES(")) {
                String name = extractParameter(functionCall);
                return searchCoaches(name);
            } else if (functionCall.startsWith("EXTRACT_SESSION_ID(")) {
                String description = extractParameter(functionCall);
                return extractSessionIdFromDescription(description);
            }
            
            return "Function not recognized: " + functionCall;
        } catch (Exception e) {
            return "Error executing function: " + e.getMessage();
        }
    }
    
    private static String extractParameter(String functionCall) {
        int start = functionCall.indexOf("(") + 1;
        int end = functionCall.lastIndexOf(")");
        return functionCall.substring(start, end).replace("\"", "").trim();
    }
    
    // New function to extract session ID from description
    private static String extractSessionIdFromDescription(String description) {
        if (description.matches(".*[Ss]ession #(\\d+).*")) {
            String sessionId = description.replaceAll(".*[Ss]ession #(\\d+).*", "$1");
            conversationMemory.put("last_session_id", sessionId);
            return "Extracted Session ID: " + sessionId;
        }
        return "Could not extract session ID from description: " + description;
    }
    
    // Function implementations
    private static List<Session> getTodaysSessions() throws SQLException {
        LocalDate today = LocalDate.now();
        return sessionService.getAllSessions().stream()
            .filter(s -> s.getStartAt() != null && s.getStartAt().toLocalDate().equals(today))
            .collect(Collectors.toList());
    }
    
    private static String getSessionsByDate(String dateString) throws SQLException {
        LocalDate date = LocalDate.parse(dateString);
        List<Session> sessions = sessionService.getAllSessions().stream()
            .filter(s -> s.getStartAt() != null && s.getStartAt().toLocalDate().equals(date))
            .collect(Collectors.toList());
        
        if (sessions.isEmpty()) {
            return "No sessions found for " + date.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        }
        
        StringBuilder result = new StringBuilder();
        result.append("Sessions for ").append(date.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))).append(":\n");
        
        // Store sessions in memory and format with IDs prominently
        recentSessions.clear(); // Clear old sessions when showing new ones
        
        for (Session session : sessions) {
            String sessionInfo = String.format("Session #%d: %s with %s at %s (Status: %s, Price: $%s)",
                session.getSessionId(),
                session.getCoachName(),
                session.getClientName(),
                session.getStartAt().format(DateTimeFormatter.ofPattern("hh:mm a")),
                session.getStatus(),
                session.getSessionPrice()
            );
            
            result.append("- ").append(sessionInfo).append("\n");
            recentSessions.add(sessionInfo);
            
            // Store individual session ID for easy reference
            conversationMemory.put("session_" + session.getSessionId(), sessionInfo);
        }
        
        return result.toString();
    }
    
    private static String getSessionsByClient(String clientName) throws SQLException {
        List<Client> matchingClients = clientService.getAllClients().stream()
            .filter(c -> c.getClientName().toLowerCase().contains(clientName.toLowerCase()))
            .collect(Collectors.toList());
        
        if (matchingClients.isEmpty()) {
            return "No clients found with name containing: " + clientName;
        }
        
        if (matchingClients.size() > 1) {
            StringBuilder result = new StringBuilder();
            result.append("Multiple clients found with name '").append(clientName).append("':\n");
            for (Client client : matchingClients) {
                result.append(String.format("- %s (Email: %s, ID: %d)\n", 
                    client.getClientName(), 
                    client.getEmail() != null ? client.getEmail() : "No email", 
                    client.getClientId()));
            }
            result.append("\nPlease specify which client you want by using their full name or email.");
            return result.toString();
        }
        
        Client client = matchingClients.get(0);
        List<Session> sessions = sessionService.getSessionsByClient(
            client.getClientId(), 
            LocalDateTime.now().minusMonths(12), 
            LocalDateTime.now().plusMonths(12)
        );
        
        if (sessions.isEmpty()) {
            return "No sessions found for client: " + client.getClientName();
        }
        
        StringBuilder result = new StringBuilder();
        result.append("Sessions for client ").append(client.getClientName()).append(":\n");
        
        // Store sessions in memory
        recentSessions.clear();
        
        for (Session session : sessions) {
            String sessionInfo = String.format("Session #%d: %s at %s (Coach: %s, Status: %s, Price: $%s)",
                session.getSessionId(),
                session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a")),
                session.getCoachName(),
                session.getStatus(),
                session.getSessionPrice()
            );
            
            result.append("- ").append(sessionInfo).append("\n");
            recentSessions.add(sessionInfo);
            conversationMemory.put("session_" + session.getSessionId(), sessionInfo);
        }
        
        return result.toString();
    }
    
    private static String getSessionsByCoach(String coachName) throws SQLException {
        List<Coach> matchingCoaches = coachService.getAllCoaches().stream()
            .filter(c -> c.getCoachName().toLowerCase().contains(coachName.toLowerCase()))
            .collect(Collectors.toList());
        
        if (matchingCoaches.isEmpty()) {
            return "No coaches found with name containing: " + coachName;
        }
        
        if (matchingCoaches.size() > 1) {
            StringBuilder result = new StringBuilder();
            result.append("Multiple coaches found with name '").append(coachName).append("':\n");
            for (Coach coach : matchingCoaches) {
                result.append(String.format("- %s (Email: %s, Specialty: %s, ID: %d)\n", 
                    coach.getCoachName(), 
                    coach.getEmail() != null ? coach.getEmail() : "No email",
                    coach.getSpecialty() != null ? coach.getSpecialty() : "No specialty",
                    coach.getCoachId()));
            }
            result.append("\nPlease specify which coach you want by using their full name or email.");
            return result.toString();
        }
        
        Coach coach = matchingCoaches.get(0);
        List<Session> sessions = sessionService.getSessionsByCoach(
            coach.getCoachId(), 
            LocalDateTime.now().minusMonths(12), 
            LocalDateTime.now().plusMonths(12)
        );
        
        if (sessions.isEmpty()) {
            return "No sessions found for coach: " + coach.getCoachName();
        }
        
        StringBuilder result = new StringBuilder();
        result.append("Sessions for coach ").append(coach.getCoachName()).append(":\n");
        
        // Store sessions in memory
        recentSessions.clear();
        
        for (Session session : sessions) {
            String sessionInfo = String.format("Session #%d: %s at %s (Client: %s, Status: %s, Price: $%s)",
                session.getSessionId(),
                session.getStartAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a")),
                session.getClientName(),
                session.getStatus(),
                session.getSessionPrice()
            );
            
            result.append("- ").append(sessionInfo).append("\n");
            recentSessions.add(sessionInfo);
            conversationMemory.put("session_" + session.getSessionId(), sessionInfo);
        }
        
        return result.toString();
    }
    
    private static String updateSessionStatus(String params) throws SQLException {
        String[] parts = params.split(",");
        if (parts.length != 2) {
            return "Invalid parameters for updating session status. Expected: sessionId, newStatus";
        }
        
        try {
            int sessionId = Integer.parseInt(parts[0].trim());
            String statusString = parts[1].trim().toUpperCase();
            
            SessionStatus newStatus = SessionStatus.valueOf(statusString);
            
            Session session = sessionService.getSessionById(sessionId);
            if (session == null) {
                return "Session #" + sessionId + " not found";
            }
            
            SessionStatus oldStatus = session.getStatus();
            session.setStatus(newStatus);
            sessionService.saveSession(session);
            
            // Update memory
            String updatedInfo = String.format("Session #%d: %s with %s at %s (Status: %s, Price: $%s)",
                session.getSessionId(),
                session.getCoachName(),
                session.getClientName(),
                session.getStartAt().format(DateTimeFormatter.ofPattern("hh:mm a")),
                session.getStatus(),
                session.getSessionPrice()
            );
            conversationMemory.put("session_" + session.getSessionId(), updatedInfo);
            
            return String.format("Session #%d status updated from %s to %s successfully!", 
                sessionId, oldStatus, newStatus);
            
        } catch (NumberFormatException e) {
            return "Invalid session ID format";
        } catch (IllegalArgumentException e) {
            return "Invalid status. Valid statuses are: SCHEDULED, COMPLETED, CANCELED, NO_SHOW";
        }
    }
    
    private static String getAllClients() throws SQLException {
        List<Client> clients = clientService.getAllClients();
        
        if (clients.isEmpty()) {
            return "No clients found in the system";
        }
        
        StringBuilder result = new StringBuilder();
        result.append("All Clients (").append(clients.size()).append(" total):\n");
        
        for (Client client : clients) {
            result.append(String.format("- %s (Email: %s, ID: %d)\n",
                client.getClientName(),
                client.getEmail() != null ? client.getEmail() : "No email",
                client.getClientId()
            ));
        }
        
        return result.toString();
    }
    
    private static String getAllCoaches() throws SQLException {
        List<Coach> coaches = coachService.getAllCoaches();
        
        if (coaches.isEmpty()) {
            return "No coaches found in the system";
        }
        
        StringBuilder result = new StringBuilder();
        result.append("All Coaches (").append(coaches.size()).append(" total):\n");
        
        for (Coach coach : coaches) {
            result.append(String.format("- %s (Email: %s, Specialty: %s, ID: %d)\n",
                coach.getCoachName(),
                coach.getEmail() != null ? coach.getEmail() : "No email",
                coach.getSpecialty() != null ? coach.getSpecialty() : "No specialty",
                coach.getCoachId()
            ));
        }
        
        return result.toString();
    }
    
    private static String searchClients(String partialName) throws SQLException {
        List<Client> clients = clientService.getAllClients().stream()
            .filter(c -> c.getClientName().toLowerCase().contains(partialName.toLowerCase()))
            .collect(Collectors.toList());
        
        if (clients.isEmpty()) {
            return "No clients found with name containing: " + partialName;
        }
        
        StringBuilder result = new StringBuilder();
        result.append("Clients matching '").append(partialName).append("':\n");
        
        for (Client client : clients) {
            result.append(String.format("- %s (Email: %s, ID: %d)\n",
                client.getClientName(),
                client.getEmail() != null ? client.getEmail() : "No email",
                client.getClientId()
            ));
        }
        
        return result.toString();
    }
    
    private static String searchCoaches(String partialName) throws SQLException {
        List<Coach> coaches = coachService.getAllCoaches().stream()
            .filter(c -> c.getCoachName().toLowerCase().contains(partialName.toLowerCase()))
            .collect(Collectors.toList());
        
        if (coaches.isEmpty()) {
            return "No coaches found with name containing: " + partialName;
        }
        
        StringBuilder result = new StringBuilder();
        result.append("Coaches matching '").append(partialName).append("':\n");
        
        for (Coach coach : coaches) {
            result.append(String.format("- %s (Email: %s, Specialty: %s, ID: %d)\n",
                coach.getCoachName(),
                coach.getEmail() != null ? coach.getEmail() : "No email",
                coach.getSpecialty() != null ? coach.getSpecialty() : "No specialty",
                coach.getCoachId()
            ));
        }
        
        return result.toString();
    }
    
    // Method to clear conversation memory (can be called from controller)
    public static void clearMemory() {
        conversationMemory.clear();
        recentSessions.clear();
    }
    
    // Method to get current memory state (for debugging)
    public static Map<String, Object> getMemoryState() {
        return new HashMap<>(conversationMemory);
    }
}
