package cohorthub.android;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import cohorthub.data.DataException;

/** The one screen of the app: toolbar on top, the selected page in the middle, the four pages at the bottom. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.top_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_export) {
                export();
            } else if (id == R.id.action_reset) {
                reset();
            } else if (id == R.id.action_about) {
                about();
            }
            return true;
        });

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment page = id == R.id.nav_timetable ? new TimetableFragment()
                    : id == R.id.nav_assignments ? new AssignmentsFragment()
                    : id == R.id.nav_insights ? new InsightsFragment()
                    : new TodayFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.content, page).commit();
            return true;
        });
        if (saved == null) {
            nav.setSelectedItemId(R.id.nav_today);
        }

        String problem = App.repo().lastProblem();
        if (problem != null && saved == null) {
            new MaterialAlertDialogBuilder(this).setTitle("Some records were skipped")
                    .setMessage(problem).setPositiveButton("OK", null).show();
        }
    }

    /** Shares the JSON export (e-mail, Drive, Messages…) so it can be imported on the Cohort Hub website. */
    private void export() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/json");
            send.putExtra(Intent.EXTRA_SUBJECT, "Cohort Hub export");
            send.putExtra(Intent.EXTRA_TEXT, App.repo().exportJson());
            startActivity(Intent.createChooser(send, getString(R.string.export)));
        } catch (DataException ex) {
            new MaterialAlertDialogBuilder(this).setTitle("Could not export").setMessage(ex.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    private void reset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset to PSe-6 data?")
                .setMessage("Your changes on this phone will be replaced by the timetable and deadlines that came with the app.")
                .setPositiveButton("Reset", (d, w) -> App.repo().resetToDefaults())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void about() {
        String version;
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ex) {
            version = "";
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cohort Hub " + version)
                .setMessage("Timetable and deadlines for group PSe-6, kept on this phone (works offline).\n\n"
                        + "Author: Rachit Ratnam Mudaliar, PSe-6\n"
                        + "Programming Java individual project, Kauno kolegija, 2026\n\n"
                        + "cohorthub.rachitmudaliar.dev")
                .setPositiveButton("OK", null)
                .show();
    }
}
