package cohorthub.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * One weekly class in the PSe-6 timetable.
 * Record: id - course - lecturer - day - start - end - room
 */
public class Lecture extends CohortItem {

    private String lecturer;
    private DayOfWeek day;
    private LocalTime start;
    private LocalTime end;
    private String room;

    public Lecture(int id, String course, String lecturer, DayOfWeek day,
                   LocalTime start, LocalTime end, String room) {
        super(id, course);
        setLecturer(lecturer);
        setDay(day);
        setTimes(start, end);
        setRoom(room);
    }

    public String getLecturer() {
        return lecturer;
    }

    public void setLecturer(String lecturer) {
        this.lecturer = requireText(lecturer, "lecturer");
    }

    public DayOfWeek getDay() {
        return day;
    }

    /** Classes only take place Monday to Friday. */
    public void setDay(DayOfWeek day) {
        if (day == null || day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            throw new IllegalArgumentException("day must be Monday to Friday");
        }
        this.day = day;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /** Start and end are set together, so the rule "start before end" can be checked. */
    public void setTimes(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("start and end time are required");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start time must be before end time");
        }
        this.start = start;
        this.end = end;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = requireText(room, "room");
    }

    /** Length of the class in minutes (used for the chart). */
    public int getMinutes() {
        return (int) java.time.Duration.between(start, end).toMinutes();
    }

    public String getDayName() {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    @Override
    public String toCsv() {
        return getId() + ";" + getCourse() + ";" + lecturer + ";" + day + ";" + start + ";" + end + ";" + room;
    }

    @Override
    public String toJson() {
        return "{\"id\":" + getId()
                + ",\"course\":" + json(getCourse())
                + ",\"lecturer\":" + json(lecturer)
                + ",\"day\":" + json(day.toString())
                + ",\"start\":" + json(start.toString())
                + ",\"end\":" + json(end.toString())
                + ",\"room\":" + json(room) + "}";
    }

    @Override
    public String toString() {
        return getDayName() + " " + start + "-" + end + "  " + getCourse() + " (" + room + ")";
    }
}
