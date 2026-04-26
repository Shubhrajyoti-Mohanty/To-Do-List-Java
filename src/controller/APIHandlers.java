package controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import dao.UserDAO;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Task;
import model.User;
import service.TaskService;

public class APIHandlers {

    // Utility to parse x-www-form-urlencoded data
    public static Map<String, String> parseFormData(String formData) {
        Map<String, String> map = new HashMap<>();
        if (formData == null || formData.isEmpty()) return map;
        String[] pairs = formData.split("&");
        try {
            for (String pair : pairs) {
                String[] kv = pair.split("=");
                if (kv.length > 1) {
                    map.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
                } else if (kv.length == 1) {
                    map.put(URLDecoder.decode(kv[0], "UTF-8"), "");
                }
            }
        } catch (java.io.UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        return map;
    }

    private static String readBody(InputStream is) {
        try (java.util.Scanner scanner = new java.util.Scanner(is, "UTF-8").useDelimiter("\\A")) {
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        // CORS Headers
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static class AuthHandler implements HttpHandler {
        private UserDAO userDAO = new UserDAO();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 200, "");
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            InputStream is = exchange.getRequestBody();
            String body = readBody(is);
            Map<String, String> params = parseFormData(body);

            String action = params.get("action");
            String username = params.get("username");
            String password = params.get("password");

            if (username == null || password == null || username.trim().isEmpty() || password.trim().isEmpty()) {
                sendResponse(exchange, 400, "{\"error\":\"Username and password are required\"}");
                return;
            }

            if ("register".equals(action)) {
                boolean success = userDAO.register(username, password);
                if (success) {
                    sendResponse(exchange, 201, "{\"message\":\"User registered successfully\"}");
                } else {
                    sendResponse(exchange, 400, "{\"error\":\"Registration failed. Username might exist.\"}");
                }
            } else if ("login".equals(action)) {
                User user = userDAO.login(username, password);
                if (user != null) {
                    sendResponse(exchange, 200, "{\"message\":\"Login successful\", \"userId\":" + user.getId() + "}");
                } else {
                    sendResponse(exchange, 401, "{\"error\":\"Invalid credentials\"}");
                }
            } else {
                sendResponse(exchange, 400, "{\"error\":\"Invalid action\"}");
            }
        }
    }

    public static class TaskHandler implements HttpHandler {
        private TaskService taskService = new TaskService();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 200, "");
                return;
            }

            InputStream is = exchange.getRequestBody();
            String body = readBody(is);
            
            // For GET and DELETE requests, we might use query parameters. For POST/PUT, body.
            Map<String, String> params = new HashMap<>();
            
            String method = exchange.getRequestMethod();
            if ("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)) {
                params.putAll(parseFormData(body));
            }
            
            // Parse query string for GET parameters
            String query = exchange.getRequestURI().getQuery();
            if (query != null) {
                params.putAll(parseFormData(query));
            }

            String userIdStr = params.get("userId");
            if (userIdStr == null) {
                sendResponse(exchange, 401, "{\"error\":\"Unauthorized: userId required\"}");
                return;
            }
            int userId = Integer.parseInt(userIdStr);

            try {
                switch (method) {
                    case "GET":
                        List<Task> tasks = taskService.getUserTasks(userId);
                        StringBuilder json = new StringBuilder("[");
                        for (int i = 0; i < tasks.size(); i++) {
                            json.append(tasks.get(i).toJson());
                            if (i < tasks.size() - 1) json.append(",");
                        }
                        json.append("]");
                        sendResponse(exchange, 200, json.toString());
                        break;

                    case "POST":
                        // Add Task
                        Task newTask = new Task();
                        newTask.setUserId(userId);
                        newTask.setTitle(params.get("title"));
                        newTask.setDescription(params.get("description"));
                        
                        String deadlineStr = params.get("deadline");
                        if (deadlineStr != null && !deadlineStr.isEmpty()) {
                            newTask.setDeadline(Date.valueOf(deadlineStr)); // Format: yyyy-mm-dd
                        }
                        
                        if (taskService.addTask(newTask)) {
                            sendResponse(exchange, 201, "{\"message\":\"Task added successfully\"}");
                        } else {
                            sendResponse(exchange, 400, "{\"error\":\"Failed to add task\"}");
                        }
                        break;

                    case "PUT":
                        // Update Task or Status
                        String taskIdStr = params.get("id");
                        if (taskIdStr == null) {
                            sendResponse(exchange, 400, "{\"error\":\"Task ID required\"}");
                            return;
                        }
                        int taskId = Integer.parseInt(taskIdStr);
                        String statusUpdateOnly = params.get("statusUpdateOnly");

                        if ("true".equals(statusUpdateOnly)) {
                            // Only update status
                            String status = params.get("status");
                            if (taskService.updateTaskStatus(taskId, userId, status)) {
                                sendResponse(exchange, 200, "{\"message\":\"Status updated successfully\"}");
                            } else {
                                sendResponse(exchange, 400, "{\"error\":\"Failed to update status\"}");
                            }
                        } else {
                            // Full update
                            Task updateTask = new Task();
                            updateTask.setId(taskId);
                            updateTask.setUserId(userId);
                            updateTask.setTitle(params.get("title"));
                            updateTask.setDescription(params.get("description"));
                            String updateDeadlineStr = params.get("deadline");
                            if (updateDeadlineStr != null && !updateDeadlineStr.isEmpty()) {
                                updateTask.setDeadline(Date.valueOf(updateDeadlineStr));
                            }
                            updateTask.setStatus(params.get("status"));

                            if (taskService.updateTask(updateTask)) {
                                sendResponse(exchange, 200, "{\"message\":\"Task updated successfully\"}");
                            } else {
                                sendResponse(exchange, 400, "{\"error\":\"Failed to update task\"}");
                            }
                        }
                        break;

                    case "DELETE":
                        String delTaskIdStr = params.get("id");
                        if (delTaskIdStr == null) {
                            sendResponse(exchange, 400, "{\"error\":\"Task ID required\"}");
                            return;
                        }
                        int delTaskId = Integer.parseInt(delTaskIdStr);
                        
                        if (taskService.deleteTask(delTaskId, userId)) {
                            sendResponse(exchange, 200, "{\"message\":\"Task deleted successfully\"}");
                        } else {
                            sendResponse(exchange, 400, "{\"error\":\"Failed to delete task\"}");
                        }
                        break;

                    default:
                        sendResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"Internal Server Error: " + e.getMessage() + "\"}");
            }
        }
    }
}
