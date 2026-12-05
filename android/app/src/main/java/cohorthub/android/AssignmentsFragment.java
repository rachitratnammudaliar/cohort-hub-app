package cohorthub.android;

import android.content.Context;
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

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import cohorthub.data.DataStore;
import cohorthub.data.ItemArray;
import cohorthub.model.Assignment;
import cohorthub.model.Status;

/** Assignments page: filters, search, add; tap to edit; hold for "mark submitted" or delete. */
public class AssignmentsFragment extends Fragment implements Repo.Listener {

    private static final String[] FILTERS = {"All", "To do", "Next 7 days", "Overdue", "Submitted"};
    private View root;
    private int filter = 0;
    private final RowAdapter adapter = new RowAdapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        root = inflater.inflate(R.layout.fragment_list, parent, false);
        ((TextInputLayout) root.findViewById(R.id.search_box)).setHint(R.string.search_assignments);
        RecyclerView list = root.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        ExtendedFloatingActionButton add = root.findViewById(R.id.add);
        add.setText(R.string.add_assignment);
        add.setOnClickListener(v -> edit(-1));
        ((TextView) root.findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { refresh(); }
        });
        root.findViewById(R.id.chips_scroll).setVisibility(View.VISIBLE);
        ChipGroup chips = root.findViewById(R.id.chips);
        for (int i = 0; i < FILTERS.length; i++) {
            Chip chip = new Chip(requireContext());
            chip.setText(FILTERS[i]);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            final int index = i;
            chip.setOnClickListener(v -> {
                filter = index;
                refresh();
            });
            chips.addView(chip);
            if (i == 0) {
                chip.setChecked(true);
            }
        }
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

    private boolean shown(Assignment a, LocalDateTime now) {
        switch (filter) {
            case 1: return a.getStatus() != Status.SUBMITTED;
            case 2: return a.getStatus() != Status.SUBMITTED && !a.getDue().isAfter(now.plusDays(7));
            case 3: return a.isOverdue(now);
            case 4: return a.getStatus() == Status.SUBMITTED;
            default: return true;
        }
    }

    private void refresh() {
        if (root == null) {
            return;
        }
        Context c = requireContext();
        DataStore store = App.repo().store();
        store.sortAssignments();
        ItemArray<Assignment> all = store.getAssignments();
        LocalDateTime now = LocalDateTime.now();
        String q = ((TextView) root.findViewById(R.id.search)).getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Ui.Row> rows = new ArrayList<>();
        int open = 0;
        for (int i = 0; i < all.size(); i++) {
            Assignment a = all.get(i);
            if (a.getStatus() != Status.SUBMITTED) {
                open++;
            }
            String text = (a.getTitle() + " " + a.getCourse()).toLowerCase(Locale.ROOT);
            if (!shown(a, now) || (!q.isEmpty() && !text.contains(q))) {
                continue;
            }
            final int index = i;
            Ui.Row r = new Ui.Row();
            r.barColor = Ui.courseColor(a.getCourse());
            r.title = a.getTitle();
            r.detail = a.getCourse() + "\n" + a.getDue().format(Ui.DUE) + "  ·  " + a.getStatus();
            r.chipText = a.timeLeft(now);
            int[] col = Ui.timeLeftColors(c, r.chipText);
            r.chipFg = col[0];
            r.chipBg = col[1];
            r.onClick = () -> edit(index);
            r.onLongClick = () -> actions(index);
            rows.add(r);
        }
        adapter.setRows(rows);
        ((TextView) root.findViewById(R.id.info)).setText(rows.size() + " of " + all.size() + " shown  ·  " + open
                + " still to do  ·  hold one for more");
    }

    private void edit(int index) {
        DataStore store = App.repo().store();
        ItemArray<Assignment> list = store.getAssignments();
        Assignment existing = index < 0 ? null : list.get(index);
        Forms.assignment(requireContext(), getParentFragmentManager(), existing, list.nextId(), store.courseNames(), a -> {
            if (existing == null) {
                list.add(a);
            } else {
                list.set(index, a);
            }
            store.sortAssignments();
            App.repo().changed();
        });
    }

    private void actions(int index) {
        Assignment a = App.repo().store().getAssignments().get(index);
        String[] options = {"Mark submitted", "Edit", "Delete"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(a.getTitle())
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        a.setStatus(Status.SUBMITTED);
                        App.repo().changed();
                    } else if (which == 1) {
                        edit(index);
                    } else {
                        App.repo().store().getAssignments().remove(index);
                        App.repo().changed();
                    }
                })
                .show();
    }
}
