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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleFragment extends Fragment {

    private RecyclerView rvSchedule;
    private FloatingActionButton fabAdd;
    private LinearLayout layoutEmptySchedule;
    private ScheduleAdapter adapter;
    private List<Schedule> scheduleList = new ArrayList<>();
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Day filter pills
    private TextView filterSenin, filterSelasa, filterRabu, filterKamis, filterJumat, filterSabtu;
    private String currentDay = "Senin";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        rvSchedule          = view.findViewById(R.id.rvSchedule);
        fabAdd              = view.findViewById(R.id.fabAddSchedule);
        layoutEmptySchedule = view.findViewById(R.id.layoutEmptySchedule);
        filterSenin         = view.findViewById(R.id.filterSenin);
        filterSelasa        = view.findViewById(R.id.filterSelasa);
        filterRabu          = view.findViewById(R.id.filterRabu);
        filterKamis         = view.findViewById(R.id.filterKamis);
        filterJumat         = view.findViewById(R.id.filterJumat);
        filterSabtu         = view.findViewById(R.id.filterSabtu);

        rvSchedule.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ScheduleAdapter(getContext(), scheduleList);
        rvSchedule.setAdapter(adapter);

        // Hide FAB on scroll down
        rvSchedule.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && fabAdd.isShown()) fabAdd.hide();
                else if (dy < 0 && !fabAdd.isShown()) fabAdd.show();
            }
        });

        // Day filter pill clicks
        filterSenin.setOnClickListener(v  -> selectDay("Senin"));
        filterSelasa.setOnClickListener(v -> selectDay("Selasa"));
        filterRabu.setOnClickListener(v   -> selectDay("Rabu"));
        filterKamis.setOnClickListener(v  -> selectDay("Kamis"));
        filterJumat.setOnClickListener(v  -> selectDay("Jumat"));
        filterSabtu.setOnClickListener(v  -> selectDay("Sabtu"));

        fabAdd.setOnClickListener(v -> startActivity(new Intent(getActivity(), AddScheduleActivity.class)));

        // Swipe to delete
        ItemTouchHelper.SimpleCallback swipe = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override public boolean onMove(@NonNull RecyclerView rv,
                    @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                if (mAuth.getCurrentUser() == null) return;
                int position = viewHolder.getAdapterPosition();
                Schedule deleted = scheduleList.get(position);
                String userId = mAuth.getCurrentUser().getUid();

                scheduleList.remove(position);
                adapter.notifyItemRemoved(position);
                updateEmptyState();

                final boolean[] undone = {false};
                Snackbar.make(rvSchedule, "Jadwal dihapus", Snackbar.LENGTH_LONG)
                        .setAction("BATALKAN", v -> {
                            undone[0] = true;
                            scheduleList.add(position, deleted);
                            adapter.notifyItemInserted(position);
                            updateEmptyState();
                        })
                        .addCallback(new Snackbar.Callback() {
                            @Override public void onDismissed(Snackbar sb, int event) {
                                if (!undone[0]) {
                                    db.collection("users").document(userId)
                                            .collection("schedules").document(deleted.getId()).delete();
                                }
                            }
                        }).show();
            }
        };
        new ItemTouchHelper(swipe).attachToRecyclerView(rvSchedule);

        // Auto-select today's day
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE", new Locale("id", "ID"));
        String todayEn = new SimpleDateFormat("EEEE", Locale.ENGLISH).format(Calendar.getInstance().getTime());
        // Map English to Indonesian day names
        String[] engDays = {"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
        String[] idDays  = {"Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu"};
        for (int i = 0; i < engDays.length; i++) {
            if (engDays[i].equals(todayEn)) {
                currentDay = idDays[i];
                break;
            }
        }
        selectDay(currentDay);
        return view;
    }

    private void selectDay(String day) {
        currentDay = day;
        Drawable active   = ContextCompat.getDrawable(requireContext(), R.drawable.bg_filter_pill_active);
        Drawable inactive = ContextCompat.getDrawable(requireContext(), R.drawable.bg_filter_pill_inactive);

        filterSenin.setBackground(day.equals("Senin")   ? active : inactive);
        filterSelasa.setBackground(day.equals("Selasa") ? active : inactive);
        filterRabu.setBackground(day.equals("Rabu")     ? active : inactive);
        filterKamis.setBackground(day.equals("Kamis")   ? active : inactive);
        filterJumat.setBackground(day.equals("Jumat")   ? active : inactive);
        filterSabtu.setBackground(day.equals("Sabtu")   ? active : inactive);

        loadJadwal(day);
    }

    private void updateEmptyState() {
        boolean empty = scheduleList.isEmpty();
        if (layoutEmptySchedule != null)
            layoutEmptySchedule.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvSchedule.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void loadJadwal(String hari) {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();
        db.collection("users").document(userId).collection("schedules")
                .whereEqualTo("hari", hari)
                .orderBy("waktuMulai")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        // BUG FIX: fallback tanpa orderBy jika index belum ada
                        loadJadwalNoOrder(userId, hari);
                        return;
                    }
                    if (value == null) return;
                    scheduleList.clear();
                    for (QueryDocumentSnapshot doc : value) {
                        scheduleList.add(doc.toObject(Schedule.class));
                    }
                    adapter.notifyDataSetChanged();
                    updateEmptyState();
                });
    }

    private void loadJadwalNoOrder(String userId, String hari) {
        db.collection("users").document(userId).collection("schedules")
                .whereEqualTo("hari", hari)
                .get()
                .addOnSuccessListener(value -> {
                    scheduleList.clear();
                    for (QueryDocumentSnapshot doc : value) {
                        scheduleList.add(doc.toObject(Schedule.class));
                    }
                    adapter.notifyDataSetChanged();
                    updateEmptyState();
                });
    }
}