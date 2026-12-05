package cohorthub.android;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import cohorthub.data.DataException;
import cohorthub.data.DataStore;
import cohorthub.data.FileService;

/**
 * Keeps the timetable and assignments for the Android app.
 * Uses the SAME DataStore and FileService classes as the desktop app; only the folder is different
 * (the app's private storage). Every change is saved at once, as phone users expect.
 */
public class Repo {

    /** A screen that wants to know when the data changes. */
    public interface Listener {
        void onDataChanged();
    }

    private static final String TAG = "CohortHub";
    private static final String[] FILES = {FileService.LECTURES_FILE, FileService.ASSIGNMENTS_FILE};

    private final Context context;
    private final DataStore store = new DataStore();
    private final FileService files = new FileService();
    private final File folder;
    private final List<Listener> listeners = new ArrayList<>();
    private String lastProblem;

    Repo(Context context) {
        this.context = context.getApplicationContext();
        this.folder = new File(this.context.getFilesDir(), "data");
        if (!new File(folder, FileService.LECTURES_FILE).exists()) {
            copyDefaults();
        }
        load();
    }

    public DataStore store() {
        return store;
    }

    /** Text describing records that were skipped at the last load, or null if all was fine. */
    public String lastProblem() {
        return lastProblem;
    }

    public void addListener(Listener l) {
        if (!listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    /** Call after every add, edit or delete: saves the files and refreshes the screens. */
    public void changed() {
        try {
            files.saveFolder(folder, store);
        } catch (DataException ex) {
            Log.e(TAG, "save failed", ex);
        }
        notifyListeners();
    }

    /** Puts back the PSe-6 timetable and deadlines that come with the app. */
    public void resetToDefaults() {
        copyDefaults();
        load();
        notifyListeners();
    }

    /** Writes the JSON export for the Cohort Hub website and returns its text. */
    public String exportJson() throws DataException {
        File out = new File(context.getCacheDir(), "cohort-hub-export.json");
        files.exportJson(out, store);
        try {
            return new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new DataException("Cannot read the export: " + ex.getMessage(), ex);
        }
    }

    private void load() {
        try {
            FileService.LoadReport report = files.loadFolder(folder, store);
            lastProblem = report.getSkippedCount() > 0 ? report.summary() + "\n\n" + report.getSkippedText() : null;
        } catch (DataException ex) {
            lastProblem = ex.getMessage();
        }
    }

    private void notifyListeners() {
        for (Listener l : new ArrayList<>(listeners)) {
            l.onDataChanged();
        }
    }

    /** The two CSV files are packed into the app (assets/defaults) when it is built. */
    private void copyDefaults() {
        folder.mkdirs();
        for (String name : FILES) {
            try (InputStream in = context.getAssets().open("defaults/" + name);
                 OutputStream out = new FileOutputStream(new File(folder, name))) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            } catch (IOException ex) {
                Log.e(TAG, "could not copy " + name, ex);
            }
        }
    }
}
