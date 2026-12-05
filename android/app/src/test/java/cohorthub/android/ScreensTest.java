package cohorthub.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Opens the app in Robolectric, visits every page, checks the PSe-6 data is shown,
 * and saves a screenshot of each page to build/screenshots (used for the download page).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
public class ScreensTest {

    @Test
    public void everyPageOpensWithTheTimetable() throws Exception {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = c.get();
        BottomNavigationView nav = a.findViewById(R.id.bottom_nav);

        assertEquals(6, App.repo().store().getLectures().size());
        assertTrue(App.repo().store().getAssignments().size() >= 6);

        int[] ids = {R.id.nav_today, R.id.nav_timetable, R.id.nav_assignments, R.id.nav_insights};
        String[] names = {"today", "timetable", "assignments", "insights"};
        for (int i = 0; i < ids.length; i++) {
            nav.setSelectedItemId(ids[i]);
            ShadowLooper.idleMainLooper();
            if (ids[i] == R.id.nav_timetable) {
                RecyclerView list = a.findViewById(R.id.list);
                assertEquals(6, list.getAdapter().getItemCount());
            }
            save(a.getWindow().getDecorView(), names[i]);
        }
        nav.setSelectedItemId(R.id.nav_today);
        ShadowLooper.idleMainLooper();
        assertTrue(((TextView) a.findViewById(R.id.greeting)).getText().length() > 0);
    }

    private static void save(View root, String name) throws Exception {
        int w = 1080, h = 2340;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, "android-" + name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
