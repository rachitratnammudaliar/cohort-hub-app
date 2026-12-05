package cohorthub.data;

import cohorthub.model.Assignment;
import cohorthub.model.Lecture;
import cohorthub.model.Status;

import java.time.DayOfWeek;
import java.time.LocalDateTime;

/**
 * Holds all lectures and assignments and answers questions about them
 * (today's classes, upcoming deadlines, counts for the chart).
 */
public class DataStore {

    private final ItemArray<Lecture> lectures = new ItemArray<>();
    private final ItemArray<Assignment> assignments = new ItemArray<>();

    public ItemArray<Lecture> getLectures() {
        return lectures;
    }

    public ItemArray<Assignment> getAssignments() {
        return assignments;
    }

    /** Timetable order: Monday first, then by start time. */
    public void sortLectures() {
        lectures.sort((a, b) -> {
            if (a.getDay() != b.getDay()) {
                return a.getDay().compareTo(b.getDay());
            }
            return a.getStart().compareTo(b.getStart());
        });
    }

    /** Earliest deadline first. */
    public void sortAssignments() {
        assignments.sort((a, b) -> a.getDue().compareTo(b.getDue()));
    }

    /** Classes on one day, in time order. Counts first, then fills an array of the exact size. */
    public Lecture[] lecturesOn(DayOfWeek day) {
        sortLectures();
        int n = 0;
        for (int i = 0; i < lectures.size(); i++) {
            if (lectures.get(i).getDay() == day) {
                n++;
            }
        }
        Lecture[] result = new Lecture[n];
        int k = 0;
        for (int i = 0; i < lectures.size(); i++) {
            if (lectures.get(i).getDay() == day) {
                result[k++] = lectures.get(i);
            }
        }
        return result;
    }

    /** Assignments not yet submitted whose deadline is within the given number of days (overdue ones included). */
    public Assignment[] dueWithin(int days, LocalDateTime now) {
        sortAssignments();
        LocalDateTime limit = now.plusDays(days);
        int n = 0;
        for (int i = 0; i < assignments.size(); i++) {
            if (isOpenBefore(assignments.get(i), limit)) {
                n++;
            }
        }
        Assignment[] result = new Assignment[n];
        int k = 0;
        for (int i = 0; i < assignments.size(); i++) {
            if (isOpenBefore(assignments.get(i), limit)) {
                result[k++] = assignments.get(i);
            }
        }
        return result;
    }

    private boolean isOpenBefore(Assignment a, LocalDateTime limit) {
        return a.getStatus() != Status.SUBMITTED && !a.getDue().isAfter(limit);
    }

    /** All course names, each only once, in the order they first appear. */
    public String[] courseNames() {
        String[] names = new String[lectures.size() + assignments.size()];
        int n = 0;
        for (int i = 0; i < lectures.size(); i++) {
            n = addIfNew(names, n, lectures.get(i).getCourse());
        }
        for (int i = 0; i < assignments.size(); i++) {
            n = addIfNew(names, n, assignments.get(i).getCourse());
        }
        String[] result = new String[n];
        for (int i = 0; i < n; i++) {
            result[i] = names[i];
        }
        return result;
    }

    private int addIfNew(String[] names, int n, String name) {
        for (int i = 0; i < n; i++) {
            if (names[i].equalsIgnoreCase(name)) {
                return n;
            }
        }
        names[n] = name;
        return n + 1;
    }

    /** Hours of class per weekday, Monday..Friday (index 0..4). Used by the chart. */
    public double[] hoursPerWeekday() {
        double[] hours = new double[5];
        for (int i = 0; i < lectures.size(); i++) {
            Lecture l = lectures.get(i);
            hours[l.getDay().getValue() - 1] += l.getMinutes() / 60.0;
        }
        return hours;
    }

    /** Number of assignments still to do for each course in names[]. Used by the chart. */
    public int[] openAssignmentsPerCourse(String[] names) {
        int[] counts = new int[names.length];
        for (int i = 0; i < assignments.size(); i++) {
            Assignment a = assignments.get(i);
            if (a.getStatus() == Status.SUBMITTED) {
                continue;
            }
            for (int c = 0; c < names.length; c++) {
                if (names[c].equalsIgnoreCase(a.getCourse())) {
                    counts[c]++;
                }
            }
        }
        return counts;
    }

    /** The class happening now or the next one to start (looks up to one week ahead). Null if there are none. */
    public NextClass nextClass(LocalDateTime now) {
        for (int d = 0; d <= 7; d++) {
            java.time.LocalDate date = now.toLocalDate().plusDays(d);
            for (Lecture l : lecturesOn(date.getDayOfWeek())) {
                LocalDateTime start = date.atTime(l.getStart());
                LocalDateTime end = date.atTime(l.getEnd());
                if (end.isAfter(now)) {
                    return new NextClass(l, start, !start.isAfter(now));
                }
            }
        }
        return null;
    }

    /** Result of nextClass(): the lecture, when it starts, and whether it is going on right now. */
    public static class NextClass {
        public final Lecture lecture;
        public final LocalDateTime start;
        public final boolean inProgress;

        NextClass(Lecture lecture, LocalDateTime start, boolean inProgress) {
            this.lecture = lecture;
            this.start = start;
            this.inProgress = inProgress;
        }
    }

    /** Total hours of class in a week. */
    public double weeklyHours() {
        double sum = 0;
        for (double h : hoursPerWeekday()) {
            sum += h;
        }
        return sum;
    }
}
