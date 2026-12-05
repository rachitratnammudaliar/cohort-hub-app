package cohorthub.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * One assignment or deadline.
 * Record: id - course - title - due date and time - status
 */
public class Assignment extends CohortItem {

    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private String title;
    private LocalDateTime due;
    private Status status;

    public Assignment(int id, String course, String title, LocalDateTime due, Status status) {
        super(id, course);
        setTitle(title);
        setDue(due);
        setStatus(status);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "title");
    }

    public LocalDateTime getDue() {
        return due;
    }

    public void setDue(LocalDateTime due) {
        if (due == null) {
            throw new IllegalArgumentException("due date is required");
        }
        this.due = due;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        this.status = status;
    }

    /** Still to do and the deadline has passed. */
    public boolean isOverdue(LocalDateTime now) {
        return status != Status.SUBMITTED && due.isBefore(now);
    }

    /** Text such as "3 days left", "5 h left", "overdue" or "done". */
    public String timeLeft(LocalDateTime now) {
        if (status == Status.SUBMITTED) {
            return "done";
        }
        if (isOverdue(now)) {
            return "overdue";
        }
        Duration left = Duration.between(now, due);
        if (left.toDays() >= 1) {
            return left.toDays() + (left.toDays() == 1 ? " day left" : " days left");
        }
        return Math.max(1, left.toHours()) + " h left";
    }

    @Override
    public String toCsv() {
        return getId() + ";" + getCourse() + ";" + title + ";" + due.format(FORMAT) + ";" + status.name();
    }

    @Override
    public String toJson() {
        return "{\"id\":" + getId()
                + ",\"course\":" + json(getCourse())
                + ",\"title\":" + json(title)
                + ",\"due\":" + json(due.format(FORMAT))
                + ",\"status\":" + json(status.name()) + "}";
    }

    @Override
    public String toString() {
        return due.format(FORMAT) + "  " + getCourse() + ": " + title + " [" + status + "]";
    }
}
