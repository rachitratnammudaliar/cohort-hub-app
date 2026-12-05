package cohorthub.android;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import cohorthub.data.DataStore;

/** Insights page: class hours per weekday and assignments still to do per course. */
public class InsightsFragment extends Fragment implements Repo.Listener {

    private static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};
    private View root;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        root = inflater.inflate(R.layout.fragment_insights, parent, false);
        return root;
    }

    @Override
    public void onStart() {
        super.onStart();
        App.repo().addListener(this);
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        App.repo().removeListener(this);
    }

    @Override
    public void onDataChanged() {
        refresh();
    }

    private void refresh() {
        DataStore store = App.repo().store();
        ((BarChartView) root.findViewById(R.id.hours_chart)).setData(WEEKDAYS, store.hoursPerWeekday(), null, " h");

        String[] courses = store.courseNames();
        int[] counts = store.openAssignmentsPerCourse(courses);
        double[] values = new double[counts.length];
        String[] shortNames = new String[courses.length];
        int[] colors = new int[courses.length];
        StringBuilder legend = new StringBuilder();
        for (int i = 0; i < courses.length; i++) {
            values[i] = counts[i];
            shortNames[i] = initials(courses[i]);
            colors[i] = Ui.courseColor(courses[i]);
            if (!shortNames[i].equals(courses[i])) {
                legend.append(shortNames[i]).append(" = ").append(courses[i]).append('\n');
            }
        }
        ((BarChartView) root.findViewById(R.id.open_chart)).setData(shortNames, values, colors, "");
        ((TextView) root.findViewById(R.id.legend)).setText(legend.toString().trim());
    }

    /** Same rule as the desktop app: "Data Management Technology" -> "DMT", "Mathematics" -> "Math". */
    static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String word : name.split(" ")) {
            if (!word.isEmpty() && Character.isUpperCase(word.charAt(0))) {
                sb.append(word.charAt(0));
            }
        }
        if (sb.length() >= 2) {
            return sb.toString();
        }
        return name.length() > 4 ? name.substring(0, 4) : name;
    }
}
