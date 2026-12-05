package cohorthub.model;

/**
 * Base class for everything stored in Cohort Hub (lectures and assignments).
 * Holds the fields both have in common: an id and a course name.
 */
public abstract class CohortItem implements Exportable {

    private int id;
    private String course;

    protected CohortItem(int id, String course) {
        setId(id);
        setCourse(course);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be a positive number, got " + id);
        }
        this.id = id;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = requireText(course, "course");
    }

    /** Checks that a text field is not empty and has no characters that would break the CSV file. */
    protected static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be empty");
        }
        if (value.contains(";") || value.contains("\n")) {
            throw new IllegalArgumentException(field + " must not contain ';' or line breaks");
        }
        return value.trim();
    }

    /** Escapes text for JSON (quotes and backslashes). */
    protected static String json(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
