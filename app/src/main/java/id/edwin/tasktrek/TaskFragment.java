package id.edwin.tasktrek;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class TaskFragment extends Fragment {

    private RecyclerView rvTask;
    private FloatingActionButton fabAddTask;
    private LinearLayout layoutEmptyTask;
    private TaskAdapter adapter;
    private android.widget.TextView tvEmptyTaskTitle;

    // Filter pills — MINGGU dihapus
    private TextView filterSemua, filterUrgent, filterSelesai;

    private List<Task> allTaskList = new ArrayList<>();
    private List<Task> taskList    = new ArrayList<>();
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String currentFilter = "semua";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task, container, false);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvTask          = view.findViewById(R.id.rvTask);
        fabAddTask      = view.findViewById(R.id.fabAddTask);
        layoutEmptyTask = view.findViewById(R.id.layoutEmptyTask);
        tvEmptyTaskTitle= view.findViewById(R.id.tvEmptyTaskTitle);

        filterSemua     = view.findViewById(R.id.filterSemua);
        filterUrgent    = view.findViewById(R.id.filterUrgent);
        filterSelesai   = view.findViewById(R.id.filterSelesai);

        fabAddTask.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), AddTaskActivity.class)));

        rvTask.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskAdapter(getContext(), taskList);
        rvTask.setAdapter(adapter);

        // Hide FAB on scroll down
        rvTask.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && fabAddTask.isShown()) fabAddTask.hide();
                else if (dy < 0 && !fabAddTask.isShown()) fabAddTask.show();
            }
        });

        // Filter pills
        filterSemua.setOnClickListener(v   -> setFilter("semua"));
        filterUrgent.setOnClickListener(v  -> setFilter("urgent"));
        filterSelesai.setOnClickListener(v -> setFilter("selesai"));

        // Swipe to delete
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override public boolean onMove(@NonNull RecyclerView rv,
                    @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                if (mAuth.getCurrentUser() == null) return;
                int position = viewHolder.getAdapterPosition();
                Task deletedTask = taskList.get(position);
                String userId = mAuth.getCurrentUser().getUid();

                taskList.remove(position);
                allTaskList.remove(deletedTask);
                adapter.notifyItemRemoved(position);
                updateEmptyState();

                final boolean[] undone = {false};
                Snackbar.make(rvTask, "Tugas dihapus", Snackbar.LENGTH_LONG)
                        .setAction("BATALKAN", v -> {
                            undone[0] = true;
                            taskList.add(position, deletedTask);
                            allTaskList.add(position, deletedTask);
                            adapter.notifyItemInserted(position);
                            updateEmptyState();
                        })
                        .addCallback(new Snackbar.Callback() {
                            @Override public void onDismissed(Snackbar sb, int event) {
                                if (!undone[0]) {
                                    db.collection("users").document(userId)
                                            .collection("tasks").document(deletedTask.getId()).delete();
                                }
                            }
                        }).show();
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(rvTask);

        loadAllTasksFromFirestore();
        return view;
    }

    private void setFilter(String filter) {
        currentFilter = filter;
        Drawable active   = ContextCompat.getDrawable(requireContext(), R.drawable.bg_filter_pill_active);
        Drawable inactive = ContextCompat.getDrawable(requireContext(), R.drawable.bg_filter_pill_inactive);

        filterSemua.setBackground(filter.equals("semua")    ? active : inactive);
        filterUrgent.setBackground(filter.equals("urgent")  ? active : inactive);
        filterSelesai.setBackground(filter.equals("selesai")? active : inactive);

        applyCurrentFilter();
    }

    private void applyCurrentFilter() {
        taskList.clear();
        for (Task t : allTaskList) {
            boolean selesai = t.isSelesai();
            switch (currentFilter) {
                case "urgent":
                    // Tampilkan tugas prioritas Tinggi yang belum selesai
                    if ("Tinggi".equals(t.getPrioritas()) && !selesai) taskList.add(t);
                    break;
                case "selesai":
                    // Tampilkan HANYA yang sudah dicentang
                    if (selesai) taskList.add(t);
                    break;
                default: // "semua"
                    // Tampilkan semua yang BELUM selesai
                    if (!selesai) taskList.add(t);
                    break;
            }
        }
        adapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = taskList.isEmpty();
        layoutEmptyTask.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvTask.setVisibility(empty ? View.GONE : View.VISIBLE);

        // Pesan berbeda per filter
        if (tvEmptyTaskTitle != null && empty) {
            switch (currentFilter) {
                case "urgent":
                    tvEmptyTaskTitle.setText("Tidak ada tugas mendesak");
                    break;
                case "selesai":
                    tvEmptyTaskTitle.setText("Belum ada tugas selesai");
                    break;
                default:
                    tvEmptyTaskTitle.setText("Semua tugas beres!");
            }
        }
    }

    private void loadAllTasksFromFirestore() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId).collection("tasks")
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    allTaskList.clear();

                    for (QueryDocumentSnapshot doc : value) {
                        // Baca manual agar isSelesai terbaca benar
                        String id         = doc.getId();
                        String namaTugas  = doc.getString("namaTugas");
                        String matkul     = doc.getString("matkul");
                        String deadline   = doc.getString("deadline");
                        String prioritas  = doc.getString("prioritas");
                        String deskripsi  = doc.getString("deskripsi");
                        // Coba baca isSelesai, fallback ke selesai jika tidak ada
                        Boolean selesaiVal = doc.getBoolean("isSelesai");
                        if (selesaiVal == null) selesaiVal = doc.getBoolean("selesai");
                        boolean selesai = Boolean.TRUE.equals(selesaiVal);

                        Task t = new Task(id,
                                namaTugas  != null ? namaTugas  : "",
                                matkul     != null ? matkul     : "",
                                deadline   != null ? deadline   : "",
                                selesai,
                                prioritas  != null ? prioritas  : "Sedang",
                                deskripsi  != null ? deskripsi  : "");
                        allTaskList.add(t);
                    }

                    // Sort: Tinggi → Sedang → Rendah
                    allTaskList.sort((a, b) ->
                            priorityOrder(a.getPrioritas()) - priorityOrder(b.getPrioritas()));
                    applyCurrentFilter();
                });
    }

    private int priorityOrder(String p) {
        if (p == null) return 1;
        switch (p) {
            case "Tinggi": return 0;
            case "Sedang": return 1;
            default:       return 2;
        }
    }
}