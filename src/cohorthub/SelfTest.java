package cohorthub;

import cohorthub.data.DataException;
import cohorthub.data.DataStore;
import cohorthub.data.FileService;
import cohorthub.data.ItemArray;
import cohorthub.model.Assignment;
import cohorthub.model.Lecture;
import cohorthub.model.Status;

import java.io.File;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Automatic checks for the logic (no GUI). Run with:  ./build.sh test
 * Prints PASS or FAIL for each check and exits with code 1 if anything failed.
 */
public class SelfTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("Cohort Hub Desktop - self test\n");

        validation();
        arrays();
        queries();
        files();

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void validation() {
        System.out.println("Validation");
        check("valid lecture is created", () ->
                new Lecture(1, "Programming Java", "N. A.", DayOfWeek.WEDNESDAY,
                        LocalTime.of(17, 5), LocalTime.of(19, 30), "PR22A 4-408") != null);
        expectError("Saturday is rejected", () ->
                new Lecture(1, "Java", "N. A.", DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(10, 0), "R1"));
        expectError("end before start is rejected", () ->
                new Lecture(1, "Java", "N. A.", DayOfWeek.MONDAY, LocalTime.of(15, 0), LocalTime.of(12, 0), "R1"));
        expectError("empty course is rejected", () ->
                new Assignment(1, "  ", "Report", LocalDateTime.now(), Status.NOT_STARTED));
        expectError("';' in a title is rejected (would break the CSV)", () ->
                new Assignment(1, "Java", "a;b", LocalDateTime.now(), Status.NOT_STARTED));
        expectError("id 0 is rejected", () ->
                new Assignment(0, "Java", "Report", LocalDateTime.now(), Status.NOT_STARTED));
    }

    private static void arrays() {
        System.out.println("\nArray algorithms (ItemArray)");
        ItemArray<Assignment> list = new ItemArray<>();
        LocalDateTime t = LocalDateTime.of(2026, 12, 1, 12, 0);
        for (int i = 1; i <= 10; i++) {      // more than the start size of 4, so the array must grow
            list.add(new Assignment(i, "Java", "Task " + i, t.plusDays(11 - i), Status.NOT_STARTED));
        }
        check("array grows to 10 items", () -> list.size() == 10);
        check("nextId is 11", () -> list.nextId() == 11);
        expectError("duplicate id is rejected", () ->
                list.add(new Assignment(3, "Java", "Again", t, Status.NOT_STARTED)));
        list.sort((a, b) -> a.getDue().compareTo(b.getDue()));
        check("insertion sort puts the earliest deadline first", () -> list.get(0).getId() == 10);
        list.remove(0);
        check("remove shifts items left", () -> list.size() == 9 && list.get(0).getId() == 9);
        check("search by id finds id 5", () -> list.get(list.findIndexById(5)).getId() == 5);
        check("search for a missing id returns -1", () -> list.findIndexById(99) == -1);
    }

    private static void queries() {
        System.out.println("\nQueries (DataStore)");
        DataStore s = new DataStore();
        s.getLectures().add(new Lecture(1, "Mathematics", "Z. B.", DayOfWeek.WEDNESDAY,
                LocalTime.of(14, 30), LocalTime.of(17, 0), "R1"));
        s.getLectures().add(new Lecture(2, "Programming Java", "N. A.", DayOfWeek.WEDNESDAY,
                LocalTime.of(17, 5), LocalTime.of(19, 30), "R2"));
        s.getLectures().add(new Lecture(3, "Mathematics", "Z. B.", DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(10, 0), "R1"));
        LocalDateTime now = LocalDateTime.of(2026, 12, 5, 10, 0);
        s.getAssignments().add(new Assignment(1, "Programming Java", "Project", now.plusDays(11), Status.IN_PROGRESS));
        s.getAssignments().add(new Assignment(2, "Mathematics", "Homework", now.plusDays(3), Status.NOT_STARTED));
        s.getAssignments().add(new Assignment(3, "Mathematics", "Old test", now.minusDays(2), Status.SUBMITTED));
        s.getAssignments().add(new Assignment(4, "Mathematics", "Late", now.minusDays(1), Status.NOT_STARTED));

        check("2 classes on Wednesday", () -> s.lecturesOn(DayOfWeek.WEDNESDAY).length == 2);
        check("Wednesday classes are in time order", () ->
                s.lecturesOn(DayOfWeek.WEDNESDAY)[0].getCourse().equals("Mathematics"));
        check("no classes on Friday", () -> s.lecturesOn(DayOfWeek.FRIDAY).length == 0);
        check("due within 7 days: overdue + homework (not submitted, not the project)", () ->
                s.dueWithin(7, now).length == 2);
        check("course names are unique", () -> s.courseNames().length == 2);
        check("hours on Wednesday = 2.5 + 2.42", () ->
                Math.abs(s.hoursPerWeekday()[2] - (150 + 145) / 60.0) < 0.001);
        ItemArray<Assignment> a = s.getAssignments();   // sorted by now, so look items up by id
        check("overdue is detected", () -> a.get(a.findIndexById(4)).isOverdue(now));
        check("submitted is never overdue", () -> !a.get(a.findIndexById(3)).isOverdue(now));
        check("time left text", () -> a.get(a.findIndexById(2)).timeLeft(now).equals("3 days left"));
    }

    private static void files() throws Exception {
        System.out.println("\nFiles (FileService)");
        FileService fs = new FileService();
        DataStore s = new DataStore();

        FileService.LoadReport good = fs.loadFolder(new File("data"), s);
        check("real data: 6 lectures read", () -> good.lecturesRead == 6);
        check("real data: nothing skipped", () -> good.getSkippedCount() == 0);

        File tmp = Files.createTempDirectory("cohorthub").toFile();
        fs.saveFolder(tmp, s);
        DataStore copy = new DataStore();
        fs.loadFolder(tmp, copy);
        check("save and load again gives the same data", () ->
                copy.getLectures().size() == s.getLectures().size()
                        && copy.getAssignments().get(0).toCsv().equals(s.getAssignments().get(0).toCsv()));

        File json = new File(tmp, "export.json");
        fs.exportJson(json, s);
        String text = new String(Files.readAllBytes(json.toPath()), "UTF-8");
        check("JSON export contains every lecture", () -> text.split("\"lecturer\"").length - 1 == 6);

        DataStore bad = new DataStore();
        FileService.LoadReport r = fs.loadFolder(new File("data/test-bad-data"), bad);
        System.out.print(indent(r.getSkippedText()));
        check("bad data: 1 good lecture kept, 6 skipped", () -> r.lecturesRead == 1);
        check("bad data: 1 good assignment kept", () -> r.assignmentsRead == 1);
        check("bad data: 9 records skipped with reasons", () -> r.getSkippedCount() == 9);

        expectError("missing folder gives DataException", () -> {
            try {
                fs.loadFolder(new File("no-such-folder"), new DataStore());
            } catch (DataException ex) {
                throw new IllegalStateException(ex.getMessage());
            }
        });
    }

    // ---------- tiny test helpers ----------

    private interface Check {
        boolean run() throws Exception;
    }

    private interface Action {
        void run() throws Exception;
    }

    private static void check(String name, Check c) {
        boolean ok;
        try {
            ok = c.run();
        } catch (Exception ex) {
            ok = false;
        }
        report(name, ok);
    }

    private static void expectError(String name, Action a) {
        boolean ok = false;
        try {
            a.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ok = true;
        } catch (Exception ex) {
            ok = false;
        }
        report(name, ok);
    }

    private static void report(String name, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
    }

    private static String indent(String text) {
        return text.isEmpty() ? "" : "        skipped -> " + text.trim().replace("\n", "\n        skipped -> ") + "\n";
    }
}
