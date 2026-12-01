package hostel.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One maintenance complaint and its full history. */
public class Complaint implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final int id;
    private final String studentUsername;
    private final String room;
    private final Category category;
    private final Priority priority;
    private final String description;
    private final LocalDateTime createdAt;
    private final List<String> history = new ArrayList<>();

    private LocalDateTime dueAt;
    private Status status = Status.OPEN;
    private String workerUsername;
    private int escalationLevel = 0;   // 0 = none, 1 = warden, 2 = chief warden

    public Complaint(int id, String studentUsername, String room, Category category,
                     Priority priority, String description, LocalDateTime now) {
        this.id = id;
        this.studentUsername = studentUsername;
        this.room = room;
        this.category = category;
        this.priority = priority;
        this.description = description;
        this.createdAt = now;
        this.dueAt = now.plusHours(priority.getLimitHours());
        addHistory(now, "Complaint raised by " + studentUsername);
    }

    public void addHistory(LocalDateTime time, String text) {
        history.add(time.format(TIME_FORMAT) + "  -  " + text);
    }

    public int getId()                  { return id; }
    public String getStudentUsername()  { return studentUsername; }
    public String getRoom()             { return room; }
    public Category getCategory()       { return category; }
    public Priority getPriority()       { return priority; }
    public String getDescription()      { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getDueAt()     { return dueAt; }
    public Status getStatus()           { return status; }
    public String getWorkerUsername()   { return workerUsername; }
    public int getEscalationLevel()     { return escalationLevel; }
    public List<String> getHistory()    { return Collections.unmodifiableList(history); }

    public void setDueAt(LocalDateTime dueAt)          { this.dueAt = dueAt; }
    public void setStatus(Status status)               { this.status = status; }
    public void setWorkerUsername(String worker)       { this.workerUsername = worker; }
    public void setEscalationLevel(int level)          { this.escalationLevel = level; }
}
