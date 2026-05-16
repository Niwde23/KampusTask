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

public class EditTaskActivity extends AppCompatActivity {

    private EditText etNama, etMatkul, etDeadline;
    private RadioGroup rgPrioritas;
    private Button btnUpdate, btnHapus;
    private FirebaseFirestore db;
    private String taskId, userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_task);

        // Make Activity look like a Bottom Sheet
        getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        getWindow().setGravity(android.view.Gravity.BOTTOM);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        etNama      = findViewById(R.id.etEditNamaTugas);
        etMatkul    = findViewById(R.id.etEditMatkul);
        etDeadline  = findViewById(R.id.etEditDeadline);
        rgPrioritas = findViewById(R.id.rgEditPrioritas);
        btnUpdate   = findViewById(R.id.btnUpdateTugas);
        btnHapus    = findViewById(R.id.btnHapusTugas);

        etDeadline.setOnClickListener(v -> showDateTimePicker());

        // Pre-fill data dari Intent
        Intent intent = getIntent();
        taskId = intent.getStringExtra("taskId");
        etNama.setText(intent.getStringExtra("namaTugas"));
        etMatkul.setText(intent.getStringExtra("matkul"));
        etDeadline.setText(intent.getStringExtra("deadline"));
        String prioritas = intent.getStringExtra("prioritas");
        if ("Rendah".equals(prioritas)) rgPrioritas.check(R.id.rbEditRendah);
        else if ("Tinggi".equals(prioritas)) rgPrioritas.check(R.id.rbEditTinggi);
        else rgPrioritas.check(R.id.rbEditSedang);

        LoginActivity.applyClayAnimation(btnUpdate);
        LoginActivity.applyClayAnimation(btnHapus);

        btnUpdate.setOnClickListener(v -> updateTask());
        btnHapus.setOnClickListener(v -> konfirmasiHapus());
    }

    private void showDateTimePicker() {
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null)
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);

        Calendar calendar = Calendar.getInstance();
        int year  = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day   = calendar.get(Calendar.DAY_OF_MONTH);

        android.app.DatePickerDialog dpd = new android.app.DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    int hour   = calendar.get(Calendar.HOUR_OF_DAY);
                    int minute = calendar.get(Calendar.MINUTE);
                    android.app.TimePickerDialog tpd = new android.app.TimePickerDialog(this,
                            (timeView, selectedHour, selectedMinute) -> {
                                // BUG FIX: konsisten pakai '/' bukan '-'
                                String dt = String.format(Locale.getDefault(),
                                        "%02d/%02d/%d %02d:%02d",
                                        selectedDay, selectedMonth + 1, selectedYear,
                                        selectedHour, selectedMinute);
                                etDeadline.setText(dt);
                            }, hour, minute, true);
                    tpd.show();
                    // BUG FIX: warna tombol agar terlihat
                    tpd.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
                    tpd.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
                }, year, month, day);
        // BUG FIX: setMinDate agar tidak bisa pilih tanggal lampau
        dpd.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dpd.show();
        dpd.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
        dpd.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
    }

    private void updateTask() {
        String nama     = etNama.getText().toString().trim();
        String matkul   = etMatkul.getText().toString().trim();
        String deadline = etDeadline.getText().toString().trim();

        String prioritas = "Sedang";
        int checkedId = rgPrioritas.getCheckedRadioButtonId();
        if (checkedId == R.id.rbEditRendah) prioritas = "Rendah";
        else if (checkedId == R.id.rbEditTinggi) prioritas = "Tinggi";

        if (nama.isEmpty() || deadline.isEmpty()) {
            Toast.makeText(this, "Nama Tugas dan Deadline wajib diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("namaTugas", nama);
        updates.put("matkul",    matkul);
        updates.put("deadline",  deadline);
        updates.put("prioritas", prioritas);

        db.collection("users").document(userId).collection("tasks").document(taskId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Tugas diperbarui!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Tugas")
                .setMessage("Yakin ingin menghapus tugas ini?")
                .setPositiveButton("Hapus", (dialog, which) -> hapusTask())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void hapusTask() {
        db.collection("users").document(userId).collection("tasks").document(taskId)
                .delete()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Tugas dihapus!", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
}
