package model;

import java.sql.Date;

public class Task {
    private int id;
    private int userId;
    private String title;
    private String description;
    private Date deadline;
    private String status;

    public Task() {}

    public Task(int id, int userId, String title, String description, Date deadline, String status) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.status = status;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getDeadline() { return deadline; }
    public void setDeadline(Date deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    // Very basic JSON representation helper
    public String toJson() {
        return "{" +
            "\"id\":" + id + "," +
            "\"userId\":" + userId + "," +
            "\"title\":\"" + escapeJson(title) + "\"," +
            "\"description\":\"" + escapeJson(description) + "\"," +
            "\"deadline\":\"" + (deadline != null ? deadline.toString() : "") + "\"," +
            "\"status\":\"" + status + "\"" +
        "}";
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
