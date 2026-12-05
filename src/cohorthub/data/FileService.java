package cohorthub.data;

import cohorthub.model.Assignment;
import cohorthub.model.CohortItem;
import cohorthub.model.Lecture;
import cohorthub.model.Status;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Reads and writes the data files.
 *
 * Folder layout:
 *   lectures.csv     id;course;lecturer;DAY;start;end;room
 *   assignments.csv  id;course;title;yyyy-MM-dd HH:mm;STATUS
 *
 * A bad line does not stop reading: it is skipped and the reason is added to the report.
 * Uses only plain java.io streams, so the same class works in the desktop app and the Android app.
 */
public class FileService {

    public static final String LECTURES_FILE = "lectures.csv";
    public static final String ASSIGNMENTS_FILE = "assignments.csv";

    /** Loads both files from a folder into the store (old data is replaced). Returns a report. */
    public LoadReport loadFolder(File folder, DataStore store) throws DataException {
        LoadReport report = new LoadReport();
        store.getLectures().clear();
        store.getAssignments().clear();
        readLectures(new File(folder, LECTURES_FILE), store.getLectures(), report);
        readAssignments(new File(folder, ASSIGNMENTS_FILE), store.getAssignments(), report);
        store.sortLectures();
        store.sortAssignments();
        return report;
    }

    /** Saves both lists into the folder. */
    public void saveFolder(File folder, DataStore store) throws DataException {
        if (!folder.exists() && !folder.mkdirs()) {
            throw new DataException("Cannot create folder " + folder, null);
        }
        writeCsv(new File(folder, LECTURES_FILE),
                "id;course;lecturer;day;start;end;room", store.getLectures());
        writeCsv(new File(folder, ASSIGNMENTS_FILE),
                "id;course;title;due;status", store.getAssignments());
    }

    /** Writes one JSON file the Cohort Hub website can import. */
    public void exportJson(File file, DataStore store) throws DataException {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.println("{");
            out.println("  \"source\": \"Cohort Hub Desktop\",");
            out.println("  \"exported\": \"" + LocalDateTime.now().format(Assignment.FORMAT) + "\",");
            out.println("  \"lectures\": [");
            writeJsonItems(out, store.getLectures());
            out.println("  ],");
            out.println("  \"assignments\": [");
            writeJsonItems(out, store.getAssignments());
            out.println("  ]");
            out.println("}");
        } catch (IOException ex) {
            throw new DataException("Cannot write " + file.getName() + ": " + ex.getMessage(), ex);
        }
    }

    // ---------- reading ----------

    private void readLectures(File file, ItemArray<Lecture> list, LoadReport report) throws DataException {
        String[][] rows = readRows(file, 7, report);
        for (String[] r : rows) {
            if (r == null) {
                continue;
            }
            try {
                Lecture l = new Lecture(parseId(r[0]), r[1], r[2], parseDay(r[3]),
                        parseTime(r[4], "start"), parseTime(r[5], "end"), r[6]);
                list.add(l);
                report.lecturesRead++;
            } catch (IllegalArgumentException ex) {
                report.skip(file.getName(), r[0], ex.getMessage());
            }
        }
    }

    private void readAssignments(File file, ItemArray<Assignment> list, LoadReport report) throws DataException {
        String[][] rows = readRows(file, 5, report);
        for (String[] r : rows) {
            if (r == null) {
                continue;
            }
            try {
                Assignment a = new Assignment(parseId(r[0]), r[1], r[2], parseDue(r[3]), parseStatus(r[4]));
                list.add(a);
                report.assignmentsRead++;
            } catch (IllegalArgumentException ex) {
                report.skip(file.getName(), r[0], ex.getMessage());
            }
        }
    }

    /**
     * Reads all lines of a CSV file and splits them into fields.
     * The first line (header) and empty lines are ignored.
     * A line with the wrong number of fields is reported and stored as null.
     */
    private String[][] readRows(File file, int fields, LoadReport report) throws DataException {
        String[] lines = readLines(file);
        String[][] rows = new String[lines.length][];
        for (int i = 1; i < lines.length; i++) {          // i = 1: skip the header
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split(";", -1);
            if (parts.length != fields) {
                report.skip(file.getName(), "line " + (i + 1),
                        "expected " + fields + " fields, found " + parts.length);
                continue;
            }
            for (int p = 0; p < parts.length; p++) {
                parts[p] = parts[p].trim();
            }
            rows[i] = parts;
        }
        return rows;
    }

    private String[] readLines(File file) throws DataException {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String[] lines = new String[16];
            int n = 0;
            String line;
            while ((line = in.readLine()) != null) {
                if (n == lines.length) {
                    String[] bigger = new String[lines.length * 2];
                    System.arraycopy(lines, 0, bigger, 0, n);
                    lines = bigger;
                }
                lines[n++] = line;
            }
            String[] result = new String[n];
            System.arraycopy(lines, 0, result, 0, n);
            return result;
        } catch (IOException ex) {
            throw new DataException("Cannot read " + file.getName() + ": " + ex.getMessage(), ex);
        }
    }

    // ---------- parsing single fields (each throws IllegalArgumentException with a clear reason) ----------

    public static int parseId(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("id is not a whole number: \"" + text + "\"");
        }
    }

    public static DayOfWeek parseDay(String text) {
        try {
            return DayOfWeek.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("unknown day: \"" + text + "\"");
        }
    }

    public static LocalTime parseTime(String text, String field) {
        try {
            return LocalTime.parse(text);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(field + " time must look like 09:00, got \"" + text + "\"");
        }
    }

    public static LocalDateTime parseDue(String text) {
        try {
            return LocalDateTime.parse(text, Assignment.FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("due must look like 2026-12-16 23:59, got \"" + text + "\"");
        }
    }

    public static Status parseStatus(String text) {
        try {
            return Status.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("unknown status: \"" + text + "\"");
        }
    }

    // ---------- writing ----------

    private void writeCsv(File file, String header, ItemArray<? extends CohortItem> list)
            throws DataException {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.println(header);
            for (int i = 0; i < list.size(); i++) {
                out.println(list.get(i).toCsv());
            }
        } catch (IOException ex) {
            throw new DataException("Cannot write " + file.getName() + ": " + ex.getMessage(), ex);
        }
    }

    private void writeJsonItems(PrintWriter out, ItemArray<? extends CohortItem> list) {
        for (int i = 0; i < list.size(); i++) {
            out.println("    " + list.get(i).toJson() + (i < list.size() - 1 ? "," : ""));
        }
    }

    /** What happened while loading: how many records were read and which were skipped and why. */
    public static class LoadReport {
        public int lecturesRead;
        public int assignmentsRead;
        private final StringBuilder skipped = new StringBuilder();
        private int skippedCount;

        void skip(String file, String record, String reason) {
            skipped.append(file).append(", record ").append(record).append(": ").append(reason).append('\n');
            skippedCount++;
        }

        public int getSkippedCount() {
            return skippedCount;
        }

        public String getSkippedText() {
            return skipped.toString();
        }

        public String summary() {
            return lecturesRead + " lectures and " + assignmentsRead + " assignments loaded"
                    + (skippedCount > 0 ? ", " + skippedCount + " bad records skipped" : "");
        }
    }
}
