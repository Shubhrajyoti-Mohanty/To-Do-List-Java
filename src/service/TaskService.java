package service;

import dao.TaskDAO;
import java.sql.Date;
import java.util.List;
import model.Task;

public class TaskService {
    
    private TaskDAO taskDAO = new TaskDAO();

    public List<Task> getUserTasks(int userId) {
        List<Task> tasks = taskDAO.getTasksByUserId(userId);
        
        long currentTimeMillis = System.currentTimeMillis();
        Date currentDate = new Date(currentTimeMillis);
        
        for (Task task : tasks) {
            // Check for overdue logic
            if ("pending".equals(task.getStatus()) && task.getDeadline() != null) {
                // If deadline is before current date, mark as overdue
                // Note: SQL Date compares just year/month/day
                if (task.getDeadline().before(currentDate)) {
                    task.setStatus("overdue");
                    taskDAO.updateTaskStatus(task.getId(), userId, "overdue");
                }
            }
        }
        return tasks;
    }

    public boolean addTask(Task task) {
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return false;
        }
        if (task.getStatus() == null || task.getStatus().trim().isEmpty()) {
            task.setStatus("pending");
        }
        return taskDAO.addTask(task);
    }
    
    public boolean updateTask(Task task) {
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return false;
        }
        return taskDAO.updateTask(task);
    }

    public boolean updateTaskStatus(int taskId, int userId, String status) {
        return taskDAO.updateTaskStatus(taskId, userId, status);
    }

    public boolean deleteTask(int taskId, int userId) {
        return taskDAO.deleteTask(taskId, userId);
    }
}
