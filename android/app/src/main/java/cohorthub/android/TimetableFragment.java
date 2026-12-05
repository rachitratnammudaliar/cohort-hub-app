package cohorthub.android;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import cohorthub.data.DataStore;
import cohorthub.data.ItemArray;
import cohorthub.model.Lecture;

/** Timetable page: every weekly class, with search; tap to edit, long-press to delete, button to add. */
public class TimetableFragment extends Fragment implements Repo.Listener {

    private View root;
    private final RowAdapter adapter = new RowAdapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        root = inflater.inflate(R.layout.fragment_list, parent, false);
        ((TextInputLayout) root.findViewById(R.id.search_box)).setHint(R.string.search_classes);
        RecyclerView list = root.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        ExtendedFloatingActionButton add = root.findViewById(R.id.add);
        add.setText(R.string.add_class);
        add.setOnClickListener(v -> edit(-1));
        ((TextView) root.findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { refresh(); }
        });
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
        if (root == null) {
            return;
        }
        DataStore store = App.repo().store();
        store.sortLectures();
        ItemArray<Lecture> lectures = store.getLectures();
        String q = ((TextView) root.findViewById(R.id.search)).getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Ui.Row> rows = new ArrayList<>();
        for (int i = 0; i < lectures.size(); i++) {
            Lecture l = lectures.get(i);
            String all = (l.getCourse() + " " + l.getLecturer() + " " + l.getRoom() + " " + l.getDayName()).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !all.contains(q)) {
                continue;
            }
            final int index = i;
            Ui.Row r = new Ui.Row();
            r.barColor = Ui.courseColor(l.getCourse());
            r.timeTop = l.getDayName().substring(0, 3);
            r.timeBottom = l.getStart().toString();
            r.title = l.getCourse();
            r.detail = l.getStart() + "–" + l.getEnd() + "  ·  " + l.getRoom() + "  ·  " + l.getLecturer();
            r.onClick = () -> edit(index);
            r.onLongClick = () -> delete(index);
            rows.add(r);
        }
        adapter.setRows(rows);
        ((TextView) root.findViewById(R.id.info)).setText(rows.size() + " of " + lectures.size() + " classes  ·  "
                + String.format(Locale.ENGLISH, "%.1f", store.weeklyHours()) + " hours a week  ·  hold a class to delete it");
    }

    private void edit(int index) {
        DataStore store = App.repo().store();
        ItemArray<Lecture> list = store.getLectures();
        Lecture existing = index < 0 ? null : list.get(index);
        Forms.lecture(requireContext(), getParentFragmentManager(), existing, list.nextId(), store.courseNames(), l -> {
            if (existing == null) {
                list.add(l);
            } else {
                list.set(index, l);
            }
            store.sortLectures();
            App.repo().changed();
        });
    }

    private void delete(int index) {
        Lecture l = App.repo().store().getLectures().get(index);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete class?")
                .setMessage(l.getCourse() + ", " + l.getDayName() + " " + l.getStart())
                .setPositiveButton("Delete", (d, w) -> {
                    App.repo().store().getLectures().remove(index);
                    App.repo().changed();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
