package id.edwin.tasktrek;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class ProfileFragment extends Fragment {

    private TextView tvProfileName, tvProfileEmail, tvTugasTotal;
    private LinearLayout btnLogout, btnPengaturanAkun;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        tvProfileName     = view.findViewById(R.id.tvProfileName);
        tvProfileEmail    = view.findViewById(R.id.tvProfileEmail);
        tvTugasTotal      = view.findViewById(R.id.tvTugasTotal);
        btnLogout         = view.findViewById(R.id.btnLogout);
        btnPengaturanAkun = view.findViewById(R.id.btnPengaturanAkun);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            userId = user.getUid();
            tvProfileEmail.setText(user.getEmail());
            loadProfil(user);
            loadTaskStatus();
        }

        // ── KELUAR ──
        btnLogout.setOnClickListener(v -> showLogoutDialog());

        // ── PENGATURAN AKUN ──
        btnPengaturanAkun.setOnClickListener(v -> showPengaturanAkunDialog());

        return view;
    }

    // ─────────────────────────────────────────────
    //  DIALOG: PENGATURAN AKUN
    // ─────────────────────────────────────────────
    private void showPengaturanAkunDialog() {
        String[] opsi = {"Ganti Nama Pengguna", "Ganti Password"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Pengaturan Akun")
                .setItems(opsi, (dialog, which) -> {
                    if (which == 0) showGantiNamaDialog();
                    else showGantiPasswordDialog();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showGantiNamaDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        String namaSekarang = (user != null && user.getDisplayName() != null)
                ? user.getDisplayName() : "";

        EditText input = new EditText(requireContext());
        input.setHint("Nama baru");
        input.setText(namaSekarang);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(requireContext())
                .setTitle("Ganti Nama Pengguna")
                .setView(input)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String namaBaru = input.getText().toString().trim();
                    if (namaBaru.isEmpty()) {
                        Toast.makeText(getContext(), "Nama tidak boleh kosong!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (user == null) return;
                    UserProfileChangeRequest req = new UserProfileChangeRequest.Builder()
                            .setDisplayName(namaBaru).build();
                    user.updateProfile(req).addOnSuccessListener(aVoid -> {
                        db.collection("users").document(userId).collection("profile")
                                .document("data").set(java.util.Collections.singletonMap("username", namaBaru));
                        tvProfileName.setText(namaBaru.toUpperCase());
                        Toast.makeText(getContext(), "Nama berhasil diubah!", Toast.LENGTH_SHORT).show();
                    }).addOnFailureListener(e ->
                            Toast.makeText(getContext(), "Gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showGantiPasswordDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Ganti Password")
                .setMessage("Link reset password akan dikirim ke:\n" + user.getEmail())
                .setPositiveButton("Kirim Email", (dialog, which) ->
                        FirebaseAuth.getInstance().sendPasswordResetEmail(user.getEmail())
                                .addOnSuccessListener(aVoid ->
                                        Toast.makeText(getContext(), "Email reset dikirim! Cek inbox kamu.", Toast.LENGTH_LONG).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(getContext(), "Gagal kirim email: " + e.getMessage(), Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Batal", null)
                .show();
    }

    // ─────────────────────────────────────────────
    //  DIALOG: KELUAR
    // ─────────────────────────────────────────────
    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Keluar Akun")
                .setMessage("Yakin ingin keluar dari akun ini?")
                .setPositiveButton("Keluar", (d, w) -> {
                    mAuth.signOut();
                    Intent i = new Intent(getActivity(), LoginActivity.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    if (getActivity() != null) getActivity().finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ─────────────────────────────────────────────
    //  DATA LOADERS
    // ─────────────────────────────────────────────
    private void loadProfil(FirebaseUser user) {
        String displayName = user.getDisplayName();
        if (displayName != null && !displayName.isEmpty()) {
            tvProfileName.setText(displayName.toUpperCase());
        } else if (user.getEmail() != null) {
            tvProfileName.setText(user.getEmail().split("@")[0].toUpperCase());
        }

        db.collection("users").document(userId).collection("profile").document("data")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String username = doc.getString("username");
                        if (username != null && !username.isEmpty())
                            tvProfileName.setText(username.toUpperCase());
                    }
                });
    }

    private void loadTaskStatus() {
        db.collection("users").document(userId).collection("tasks")
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    int total = value.size(), selesai = 0;
                    for (QueryDocumentSnapshot doc : value) {
                        Boolean done = doc.getBoolean("isSelesai");
                        if (Boolean.TRUE.equals(done)) selesai++;
                    }
                    int aktif = total - selesai;
                    tvTugasTotal.setText(aktif > 0 ? aktif + " AKTIF" : "SEMUA BERES");
                });
    }
}