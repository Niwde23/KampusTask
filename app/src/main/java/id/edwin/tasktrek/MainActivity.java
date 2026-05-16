package id.edwin.tasktrek;

import android.app.AlarmManager;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private LinearLayout navBtnHome, navBtnTask, navBtnSchedule, navBtnProfile;
    private ImageView iconHome, iconTask, iconSchedule, iconProfile;
    private TextView lblHome, lblTask, lblSchedule, lblProfile;
    private TextView btnBell;
    private int activeNavIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Apply status bar insets to the shared AppBar (push it down by status bar height)
        View sharedAppBar = findViewById(R.id.sharedAppBar);
        ViewCompat.setOnApplyWindowInsetsListener(sharedAppBar, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, 0);
            // Also adjust height to include status bar
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            lp.height = (int) (56 * getResources().getDisplayMetrics().density) + bars.top;
            v.setLayoutParams(lp);
            return insets;
        });

        // Bind nav items
        navBtnHome     = findViewById(R.id.navBtnHome);
        navBtnTask     = findViewById(R.id.navBtnTask);
        navBtnSchedule = findViewById(R.id.navBtnSchedule);
        navBtnProfile  = findViewById(R.id.navBtnProfile);
        iconHome       = findViewById(R.id.iconHome);
        iconTask       = findViewById(R.id.iconTask);
        iconSchedule   = findViewById(R.id.iconSchedule);
        iconProfile    = findViewById(R.id.iconProfile);
        lblHome        = (TextView) navBtnHome.getChildAt(1);
        lblTask        = (TextView) navBtnTask.getChildAt(1);
        lblSchedule    = (TextView) navBtnSchedule.getChildAt(1);
        lblProfile     = (TextView) navBtnProfile.getChildAt(1);

        // Bind AppBar buttons
        btnBell = findViewById(R.id.btnBell);

        // Initial fragment
        if (savedInstanceState == null) {
            loadFragment(new DashboardFragment(), false);
        }
        setActiveNav(0);

        // ======== NAV BUTTON LISTENERS ========
        navBtnHome.setOnClickListener(v -> { if (activeNavIndex != 0) { setActiveNav(0); loadFragment(new DashboardFragment(), true); } });
        navBtnTask.setOnClickListener(v -> { if (activeNavIndex != 1) { setActiveNav(1); loadFragment(new TaskFragment(), true); } });
        navBtnSchedule.setOnClickListener(v -> { if (activeNavIndex != 2) { setActiveNav(2); loadFragment(new ScheduleFragment(), true); } });
        navBtnProfile.setOnClickListener(v -> { if (activeNavIndex != 3) { setActiveNav(3); loadFragment(new ProfileFragment(), true); } });

        // ======== BELL → Upcoming Deadlines ========
        btnBell.setOnClickListener(v -> showNotifications());

        // ======== Minta Izin Notifikasi (Android 13+) ========
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Cek ulang izin exact alarm setiap kali kembali ke app (misal setelah dari Settings)
        checkExactAlarmPermission();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        101);
                return; // Tanya notif dulu, exact alarm dicek di onResume
            }
        }
        // Langsung cek exact alarm jika notif sudah granted
        checkExactAlarmPermission();
    }

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                // Tampilkan dialog sekali agar user izinkan alarm tepat waktu
                new android.app.AlertDialog.Builder(this)
                    .setTitle("Aktifkan Alarm Tepat Waktu")
                    .setMessage("Agar notifikasi jadwal & tugas muncul tepat waktu, izinkan KampusTask untuk menjadwalkan alarm.\n\nPilih 'Izinkan' di halaman berikutnya.")
                    .setPositiveButton("Buka Pengaturan", (d, w) -> {
                        android.content.Intent i = new android.content.Intent(
                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        i.setData(android.net.Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifikasi diaktifkan!", Toast.LENGTH_SHORT).show();
            }
            // Setelah notif, cek exact alarm
            checkExactAlarmPermission();
        }
    }


    private View makeDivider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#CCCCCC"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        v.setLayoutParams(lp);
        return v;
    }

    private void showAboutDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("📚 KampusTask")
                .setMessage("KampusTask v1.0\n\nAplikasi manajemen tugas & jadwal kuliah untuk mahasiswa produktif.\n\nDibuat dengan ❤️ oleh Edwin")
                .setPositiveButton("TUTUP", null)
                .show();
    }

    // ─── BELL — UPCOMING DEADLINES ───────────────────────────────────────────
    private void showNotifications() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Login dulu untuk melihat notifikasi", Toast.LENGTH_SHORT).show();
            return;
        }

        // Fetch semua tugas user (tanpa compound query agar tidak butuh index)
        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("tasks")
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<String> urgent = new ArrayList<>();
                    List<String> upcoming = new ArrayList<>();

                    SimpleDateFormat sdfDisplay  = new SimpleDateFormat("dd MMM yyyy HH:mm", new Locale("id"));
                    // BUG FIX: parse dengan format lengkap termasuk jam
                    SimpleDateFormat sdfWithTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                    SimpleDateFormat sdfDateOnly = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

                    long now = System.currentTimeMillis();
                    long threeDays = 3L * 24 * 60 * 60 * 1000;

                    for (QueryDocumentSnapshot doc : snapshot) {
                        Boolean selesai = doc.getBoolean("isSelesai");
                        if (Boolean.TRUE.equals(selesai)) continue;

                        String namaTugas = doc.getString("namaTugas");
                        String deadline  = doc.getString("deadline");
                        String prioritas = doc.getString("prioritas");
                        if (namaTugas == null) namaTugas = "Tugas";

                        String deadlineDisplay = deadline != null ? deadline : "-";
                        boolean isUrgent = false;

                        if (deadline != null && !deadline.isEmpty()) {
                            try {
                                java.util.Date dlDate = null;
                                // Coba parse dengan jam dulu, fallback ke tanggal saja
                                try { dlDate = sdfWithTime.parse(deadline); } catch (Exception ignored) {}
                                if (dlDate == null) { try { dlDate = sdfDateOnly.parse(deadline); } catch (Exception ignored) {} }
                                if (dlDate != null) {
                                    deadlineDisplay = sdfDisplay.format(dlDate);
                                    long diff = dlDate.getTime() - now;
                                    isUrgent = diff <= threeDays; // urgent jika <= 3 hari (termasuk lewat)
                                }
                            } catch (Exception ignored) {
                                deadlineDisplay = deadline;
                            }
                        }

                        String priTag = prioritas != null ? "  [" + prioritas + "]" : "";
                        String label  = namaTugas + "\n    " + deadlineDisplay + priTag;

                        if (isUrgent) {
                            urgent.add("[MENDESAK] " + label);
                        } else {
                            upcoming.add(label);
                        }
                    }

                    List<String> all = new ArrayList<>();
                    all.addAll(urgent);   // urgent dulu
                    all.addAll(upcoming); // lalu yang lain

                    showNotifDialog(all);
                })
                .addOnFailureListener(e -> {
                    // Log error detail ke Toast untuk debug
                    String msg = e.getMessage() != null ? e.getMessage() : "Unknown error";
                    Toast.makeText(this, "Error: " + msg, Toast.LENGTH_LONG).show();
                });
    }


    private void showNotifDialog(List<String> items) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(32));

        // Handle bar
        View handle = new View(this);
        handle.setBackgroundColor(Color.parseColor("#111111"));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(48), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(20);
        handle.setLayoutParams(handleLp);
        root.addView(handle);

        // Header
        TextView hdr = new TextView(this);
        hdr.setText("PENGINGAT TUGAS");
        hdr.setTextSize(18);
        hdr.setTypeface(null, android.graphics.Typeface.BOLD);
        hdr.setTextColor(Color.parseColor("#111111"));
        hdr.setPadding(0, 0, 0, dp(8));
        root.addView(hdr);

        TextView sub = new TextView(this);
        sub.setText("[MENDESAK] = deadline <= 3 hari");
        sub.setTextSize(12);
        sub.setTextColor(Color.parseColor("#888888"));
        sub.setPadding(0, 0, 0, dp(20));
        root.addView(sub);

        root.addView(makeDivider());

        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Semua tugas sudah selesai!\nTidak ada deadline mendekat.");
            empty.setTextSize(15);
            empty.setTextColor(Color.parseColor("#555555"));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(24), 0, dp(24));
            root.addView(empty);
        } else {
            ScrollView sv = new ScrollView(this);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);

            for (String item : items) {
                TextView tv = new TextView(this);
                tv.setText(item);
                tv.setTextSize(14);
                tv.setTextColor(Color.parseColor("#111111"));
                tv.setPadding(0, dp(14), 0, dp(14));
                tv.setTypeface(null, android.graphics.Typeface.BOLD);

                View divLine = new View(this);
                divLine.setBackgroundColor(Color.parseColor("#EEEEEE"));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
                divLine.setLayoutParams(dlp);

                list.addView(tv);
                list.addView(divLine);
            }
            sv.addView(list);
            LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(280));
            sv.setLayoutParams(svLp);
            root.addView(sv);
        }

        // Close button (Yellow pill)
        TextView closeBtn = new TextView(this);
        closeBtn.setText("TUTUP");
        closeBtn.setTextSize(15);
        closeBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        closeBtn.setTextColor(Color.parseColor("#111111"));
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_nav_active_pill));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        btnLp.topMargin = dp(20);
        closeBtn.setLayoutParams(btnLp);
        closeBtn.setPadding(0, 0, 0, 0);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        root.addView(closeBtn);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setBackgroundDrawable(ContextCompat.getDrawable(this, R.drawable.bg_bottom_sheet));
        }
        dialog.show();
    }

    // ─── HELPERS ─────────────────────────────────────────────────────────────
    private void loadFragment(Fragment fragment, boolean animate) {
        androidx.fragment.app.FragmentTransaction tx =
                getSupportFragmentManager().beginTransaction();
        if (animate) tx.setCustomAnimations(R.anim.fragment_slide_in, R.anim.fragment_slide_out);
        tx.replace(R.id.fragmentContainer, fragment).commit();
    }

    private void setActiveNav(int index) {
        activeNavIndex = index;
        LinearLayout[] buttons = {navBtnHome, navBtnTask, navBtnSchedule, navBtnProfile};
        ImageView[]    icons   = {iconHome, iconTask, iconSchedule, iconProfile};
        TextView[]     labels  = {lblHome, lblTask, lblSchedule, lblProfile};

        for (int i = 0; i < 4; i++) {
            if (i == index) {
                buttons[i].setBackground(ContextCompat.getDrawable(this, R.drawable.bg_nav_active_pill));
                icons[i].setAlpha(1.0f);
                labels[i].setTextColor(0xFF111111);
            } else {
                buttons[i].setBackground(null);
                icons[i].setAlpha(0.45f);
                labels[i].setTextColor(0xFF888888);
            }
        }
    }

    /** Public: dipanggil dari Fragment untuk navigasi ke tab tertentu (0=home,1=task,2=schedule,3=profile) */
    public void navigateTo(int index) {
        Fragment[] fragments = {
                new DashboardFragment(), new TaskFragment(),
                new ScheduleFragment(),  new ProfileFragment()
        };
        if (index < 0 || index >= fragments.length) return;
        setActiveNav(index);
        loadFragment(fragments[index], true);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}