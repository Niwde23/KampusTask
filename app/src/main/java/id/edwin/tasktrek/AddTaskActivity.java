package id.edwin.tasktrek;

import android.os.Bundle;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class AddTaskActivity extends AppCompatActivity {

    private EditText etNamaTugas, etMatkulTugas, etDeadline;
    private Spinner spinnerPengingat;
    private RadioGroup rgPrioritas;
    private Button btnSimpan;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Menit sebelum deadline untuk tiap pilihan pengingat
    private final int[] reminderMinutes = {30, 60, 180, 1440, 4320};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        // Make Activity look like a Bottom Sheet
        getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        getWindow().setGravity(android.view.Gravity.BOTTOM);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        etNamaTugas      = findViewById(R.id.etNamaTugas);
        etMatkulTugas    = findViewById(R.id.etMatkulTugas);
        etDeadline       = findViewById(R.id.etDeadline);
        spinnerPengingat = findViewById(R.id.spinnerPengingat);
        rgPrioritas      = findViewById(R.id.rgPrioritas);
        btnSimpan        = findViewById(R.id.btnSimpanTugas);

        // Date & Time Picker Setup
        etDeadline.setOnClickListener(v -> showDateTimePicker());

        // Setup Spinner Pengingat
        ArrayAdapter<String> adpPengingat = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"30 Menit sebelum", "1 Jam sebelum", "3 Jam sebelum",
                             "1 Hari sebelum", "3 Hari sebelum"});
        spinnerPengingat.setAdapter(adpPengingat);
        spinnerPengingat.setSelection(1); // Default: 1 Jam

        LoginActivity.applyClayAnimation(btnSimpan);
        btnSimpan.setOnClickListener(v -> simpanKeFirestore());
    }

    private void showDateTimePicker() {
        // Tutup keyboard sebelum tampilkan dialog
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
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
                                String dt = String.format(Locale.getDefault(),
                                        "%02d/%02d/%d %02d:%02d",
                                        selectedDay, selectedMonth + 1, selectedYear,
                                        selectedHour, selectedMinute);
                                etDeadline.setText(dt);
                            }, hour, minute, true);
                    tpd.show();
                    // Paksa warna tombol OK/Batal agar terlihat
                    tpd.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
                    tpd.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
                }, year, month, day);
        dpd.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dpd.show();
        // Paksa warna tombol OK/Batal agar terlihat
        dpd.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
        dpd.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
    }

    private void simpanKeFirestore() {
        String nama      = etNamaTugas.getText().toString().trim();
        String matkul    = etMatkulTugas.getText().toString().trim();
        String deadline  = etDeadline.getText().toString().trim();
        
        String prioritas = "Sedang";
        int checkedId = rgPrioritas.getCheckedRadioButtonId();
        if (checkedId == R.id.rbRendah) prioritas = "Rendah";
        else if (checkedId == R.id.rbTinggi) prioritas = "Tinggi";
        int offsetMin    = reminderMinutes[spinnerPengingat.getSelectedItemPosition()];

        if (nama.isEmpty() || deadline.isEmpty()) {
            Toast.makeText(this, "Nama Tugas dan Deadline wajib diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String taskId = UUID.randomUUID().toString();

        // Simpan sebagai Map agar field name PERSIS sama di Firestore
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("id",        taskId);
        data.put("namaTugas", nama);
        data.put("matkul",    matkul);
        data.put("deadline",  deadline);
        data.put("prioritas", prioritas);
        data.put("deskripsi", "");
        data.put("isSelesai", false);   // Field HARUS isSelesai bukan selesai

        db.collection("users").document(userId).collection("tasks").document(taskId)
                .set(data)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Tugas berhasil disimpan!", Toast.LENGTH_SHORT).show();
                    int notifId   = taskId.hashCode();
                    String title  = "Deadline Tugas: " + nama;
                    String message = "Tugas " + matkul + " deadline dalam " +
                            spinnerPengingat.getSelectedItem().toString() + "!";
                    AlarmHelper.setTaskAlarm(this, deadline, offsetMin, title, message, notifId);
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal simpan: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}