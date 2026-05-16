package id.edwin.tasktrek;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private TextView tvGreeting, tvHariTanggal, tvTotalTugas, tvTugasSelesai, tvMatkulUrgent;
    private TextView btnViewAllSchedule;
    // Kartu jadwal hari ini
    private TextView tvJadwalBadge, tvJadwalMatkul, tvJadwalDetail;
    // Mini stats
    private TextView tvExamsSoon, tvDayStreak;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Launcher izin notifikasi Android 13+
    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) DeadlineChecker.check(requireContext());
            });

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvGreeting         = view.findViewById(R.id.tvGreeting);
        tvHariTanggal      = view.findViewById(R.id.tvHariTanggal);
        tvTotalTugas       = view.findViewById(R.id.tvTotalTugas);
        tvTugasSelesai     = view.findViewById(R.id.tvTugasSelesai);
        tvMatkulUrgent     = view.findViewById(R.id.tvMatkulUrgent);
        btnViewAllSchedule = view.findViewById(R.id.btnViewAllSchedule);
        tvJadwalBadge      = view.findViewById(R.id.tvJadwalBadge);
        tvJadwalMatkul     = view.findViewById(R.id.tvJadwalMatkul);
        tvJadwalDetail     = view.findViewById(R.id.tvJadwalDetail);
        tvExamsSoon        = view.findViewById(R.id.tvExamsSoon);
        tvDayStreak        = view.findViewById(R.id.tvDayStreak);

        // ── Tanggal hari ini ──
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, dd MMMM yyyy", new Locale("id", "ID"));
        tvHariTanggal.setText(sdf.format(Calendar.getInstance().getTime()));

        // ── Greeting ──
        FirebaseUser user = mAuth.getCurrentUser();
        String userName = "KAMU";
        if (user != null) {
            String dn = user.getDisplayName();
            if (dn != null && !dn.isEmpty()) userName = dn.toUpperCase();
            else if (user.getEmail() != null) userName = user.getEmail().split("@")[0].toUpperCase();
        }
        tvGreeting.setText("HALO, " + userName + "!");

        // ── LIHAT SEMUA → ScheduleFragment ──
        if (btnViewAllSchedule != null) {
            btnViewAllSchedule.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateTo(2);
                }
            });
        }

        loadTugasStats();
        loadUrgentTask();
        loadJadwalHariIni();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                DeadlineChecker.check(requireContext());
            } else {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            DeadlineChecker.check(requireContext());
        }
    }

    // ─────────────────────────────────────────────
    //  1. STATISTIK TUGAS
    // ─────────────────────────────────────────────
    private void loadTugasStats() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId).collection("tasks")
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    int total = value.size(), selesai = 0;
                    for (QueryDocumentSnapshot doc : value) {
                        Boolean done = doc.getBoolean("isSelesai");
                        if (Boolean.TRUE.equals(done)) selesai++;
                    }
                    int aktif = total - selesai;
                    if (tvTugasSelesai != null)
                        tvTugasSelesai.setText(selesai + " / " + total + " Tugas Selesai");
                    if (tvExamsSoon != null)
                        tvExamsSoon.setText(String.valueOf(aktif));
                    if (tvDayStreak != null)
                        tvDayStreak.setText(String.valueOf(selesai));
                });
    }

    // ─────────────────────────────────────────────
    //  2. TUGAS URGENT
    // ─────────────────────────────────────────────
    private void loadUrgentTask() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        // Load SEMUA tugas, filter di client agar tidak bergantung pada tipe field Firestore
        db.collection("users").document(userId).collection("tasks")
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    Task urgentTask = null;
                    Task anyActiveTask = null;

                    for (QueryDocumentSnapshot doc : value) {
                        Boolean selesai = doc.getBoolean("isSelesai");
                        boolean isDone = Boolean.TRUE.equals(selesai);
                        if (!isDone) {
                            String prioritas = doc.getString("prioritas");
                            if (anyActiveTask == null) anyActiveTask = doc.toObject(Task.class);
                            if ("Tinggi".equals(prioritas) && urgentTask == null) {
                                urgentTask = doc.toObject(Task.class);
                            }
                        }
                    }

                    Task tampilkan = urgentTask != null ? urgentTask : anyActiveTask;
                    if (tampilkan != null) {
                        if (tvTotalTugas != null)
                            tvTotalTugas.setText(tampilkan.getNamaTugas().toUpperCase());
                        if (tvMatkulUrgent != null) {
                            String mk = tampilkan.getMatkul() != null ? tampilkan.getMatkul() : "";
                            String dl = tampilkan.getDeadline() != null
                                    ? "  ⏰ " + tampilkan.getDeadline() : "";
                            tvMatkulUrgent.setText(mk + dl);
                        }
                    } else {
                        if (tvTotalTugas != null) tvTotalTugas.setText("SEMUA BERES!");
                        if (tvMatkulUrgent != null) tvMatkulUrgent.setText("Tidak ada tugas aktif");
                    }
                });
    }

    // ─────────────────────────────────────────────
    //  3. JADWAL HARI INI
    // ─────────────────────────────────────────────
    private void loadJadwalHariIni() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        // Dapatkan nama hari Indonesia
        String[] hariId = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
        int dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1;
        String hariIni = hariId[dayIdx];

        db.collection("users").document(userId).collection("schedules")
                .whereEqualTo("hari", hariIni)
                .limit(1)
                .get()
                .addOnSuccessListener(value -> {
                    if (!value.isEmpty()) {
                        QueryDocumentSnapshot doc =
                                (QueryDocumentSnapshot) value.getDocuments().get(0);
                        // Field yang benar di Firestore adalah 'mataKuliah'
                        String matkul  = doc.getString("mataKuliah");
                        String ruangan = doc.getString("ruangan");
                        String mulai   = doc.getString("waktuMulai");
                        String selesai = doc.getString("waktuSelesai");

                        if (tvJadwalBadge != null)
                            tvJadwalBadge.setText(hariIni);
                        if (tvJadwalMatkul != null && matkul != null)
                            tvJadwalMatkul.setText(matkul.toUpperCase());
                        if (tvJadwalDetail != null) {
                            String ruanganTeks = (ruangan != null && !ruangan.isEmpty())
                                    ? ruangan + "  " : "";
                            String jamTeks = (mulai != null) ? mulai : "";
                            String selesaiTeks = (selesai != null && !selesai.isEmpty())
                                    ? " - " + selesai : "";
                            tvJadwalDetail.setText(ruanganTeks + jamTeks + selesaiTeks);
                        }
                    } else {
                        // Tidak ada kelas hari ini
                        if (tvJadwalBadge != null)
                            tvJadwalBadge.setText("Tidak ada jadwal hari ini");
                        if (tvJadwalMatkul != null)
                            tvJadwalMatkul.setText("Tidak ada kelas");
                        if (tvJadwalDetail != null)
                            tvJadwalDetail.setText("Tidak ada kelas hari ini");
                    }
                })
                .addOnFailureListener(e -> {
                    // Fallback jika index belum ada
                    loadJadwalHariIniNoOrder(userId, hariIni);
                });
    }

    /** Fallback tanpa orderBy jika Firestore index belum ter-build */
    private void loadJadwalHariIniNoOrder(String userId, String hariIni) {
        db.collection("users").document(userId).collection("schedules")
                .whereEqualTo("hari", hariIni)
                .limit(1)
                .get()
                .addOnSuccessListener(value -> {
                    if (!value.isEmpty()) {
                        QueryDocumentSnapshot doc =
                                (QueryDocumentSnapshot) value.getDocuments().get(0);
                        // Field yang benar di Firestore adalah 'mataKuliah'
                        String matkul  = doc.getString("mataKuliah");
                        String ruangan = doc.getString("ruangan");
                        String mulai   = doc.getString("waktuMulai");
                        String selesai = doc.getString("waktuSelesai");

                        if (tvJadwalBadge != null)
                            tvJadwalBadge.setText(hariIni);
                        if (tvJadwalMatkul != null && matkul != null)
                            tvJadwalMatkul.setText(matkul.toUpperCase());
                        if (tvJadwalDetail != null) {
                            String ruanganTeks = (ruangan != null && !ruangan.isEmpty())
                                    ? ruangan + "  " : "";
                            String jamTeks = (mulai != null) ? mulai : "";
                            String selesaiTeks = (selesai != null && !selesai.isEmpty())
                                    ? " - " + selesai : "";
                            tvJadwalDetail.setText(ruanganTeks + jamTeks + selesaiTeks);
                        }
                    } else {
                        if (tvJadwalBadge != null)
                            tvJadwalBadge.setText("Tidak ada jadwal hari ini");
                        if (tvJadwalMatkul != null)
                            tvJadwalMatkul.setText("Tidak ada kelas");
                        if (tvJadwalDetail != null)
                            tvJadwalDetail.setText("Tidak ada kelas hari ini");
                    }
                });
    }
}