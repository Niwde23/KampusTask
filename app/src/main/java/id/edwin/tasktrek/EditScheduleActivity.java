package id.edwin.tasktrek;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;
import java.util.Calendar;
import java.util.Locale;

public class EditScheduleActivity extends AppCompatActivity {

    private EditText etMatkul, etRuangan, etMulai, etSelesai;
    private Spinner spinnerHari;
    private Button btnUpdate, btnHapus;
    private FirebaseFirestore db;
    private String scheduleId, userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_schedule);

        // Make Activity look like a Bottom Sheet
        getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        getWindow().setGravity(android.view.Gravity.BOTTOM);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        etMatkul = findViewById(R.id.etEditMatkul);
        etRuangan = findViewById(R.id.etEditRuangan);
        etMulai = findViewById(R.id.etEditWaktuMulai);
        etSelesai = findViewById(R.id.etEditWaktuSelesai);
        spinnerHari = findViewById(R.id.spinnerEditHari);
        btnUpdate = findViewById(R.id.btnUpdateJadwal);
        btnHapus = findViewById(R.id.btnHapusJadwal);

        // Setup Spinner Hari
        String[] hariArray = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, hariArray);
        spinnerHari.setAdapter(adapter);

        // Pre-fill dari Intent
        Intent intent = getIntent();
        scheduleId = intent.getStringExtra("scheduleId");
        etMatkul.setText(intent.getStringExtra("mataKuliah"));
        etRuangan.setText(intent.getStringExtra("ruangan"));
        etMulai.setText(intent.getStringExtra("waktuMulai"));
        etSelesai.setText(intent.getStringExtra("waktuSelesai"));
        String hari = intent.getStringExtra("hari");
        if (hari != null) {
            for (int i = 0; i < hariArray.length; i++) {
                if (hariArray[i].equals(hari)) { spinnerHari.setSelection(i); break; }
            }
        }

        LoginActivity.applyClayAnimation(btnUpdate);
        LoginActivity.applyClayAnimation(btnHapus);

        etMulai.setOnClickListener(v -> showTimePicker(etMulai));
        etSelesai.setOnClickListener(v -> showTimePicker(etSelesai));

        btnUpdate.setOnClickListener(v -> updateJadwal());
        btnHapus.setOnClickListener(v -> konfirmasiHapus());
    }

    private void showTimePicker(EditText editText) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        
        android.app.TimePickerDialog timePickerDialog = new android.app.TimePickerDialog(this,
                (view, selectedHour, selectedMinute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);
                    editText.setText(time);
                }, hour, minute, true);
        timePickerDialog.show();
        // BUG FIX: paksa warna tombol agar terlihat
        timePickerDialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
        timePickerDialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
    }

    private void updateJadwal() {
        String matkul = etMatkul.getText().toString().trim();
        String ruangan = etRuangan.getText().toString().trim();
        String mulai = etMulai.getText().toString().trim();
        String selesai = etSelesai.getText().toString().trim();
        String hari = spinnerHari.getSelectedItem().toString();

        // BUG FIX: ruangan boleh kosong (tidak semua kelas punya ruangan tetap)
        if (matkul.isEmpty() || mulai.isEmpty()) {
            Toast.makeText(this, "Mata Kuliah dan Waktu Mulai wajib diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("mataKuliah", matkul);
        updates.put("ruangan", ruangan);
        updates.put("waktuMulai", mulai);
        updates.put("waktuSelesai", selesai);
        updates.put("hari", hari);

        db.collection("users").document(userId).collection("schedules").document(scheduleId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Jadwal diperbarui!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Jadwal")
                .setMessage("Yakin ingin menghapus jadwal ini?")
                .setPositiveButton("Hapus", (dialog, which) ->
                        db.collection("users").document(userId).collection("schedules").document(scheduleId)
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Jadwal dihapus!", Toast.LENGTH_SHORT).show();
                                    finish();
                                }))
                .setNegativeButton("Batal", null)
                .show();
    }
}
