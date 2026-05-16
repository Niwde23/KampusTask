package id.edwin.tasktrek;

import android.os.Bundle;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class AddScheduleActivity extends AppCompatActivity {

    private EditText etMatkul, etRuangan, etWaktuMulai, etWaktuSelesai;
    private Spinner spinnerHari;
    private RadioGroup rgPengingat;
    private Button btnSimpan;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_schedule);

        // Make Activity look like a Bottom Sheet
        getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        getWindow().setGravity(android.view.Gravity.BOTTOM);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        etMatkul = findViewById(R.id.etMatkul);
        etRuangan = findViewById(R.id.etRuangan);
        etWaktuMulai = findViewById(R.id.etWaktuMulai);
        etWaktuSelesai = findViewById(R.id.etWaktuSelesai);
        spinnerHari = findViewById(R.id.spinnerHari);
        rgPengingat = findViewById(R.id.rgPengingat);
        btnSimpan = findViewById(R.id.btnSimpanJadwal);

        // Animasi clay bouncy pada tombol simpan
        LoginActivity.applyClayAnimation(btnSimpan);

        // Setup Dropdown Hari
        String[] hariArray = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, hariArray);
        spinnerHari.setAdapter(adapter);

        etWaktuMulai.setOnClickListener(v -> showTimePicker(etWaktuMulai));
        etWaktuSelesai.setOnClickListener(v -> showTimePicker(etWaktuSelesai));

        btnSimpan.setOnClickListener(v -> simpanKeFirestore());
    }

    private void showTimePicker(EditText editText) {
        // Tutup keyboard agar dialog tidak tertutup
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null)
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);

        Calendar calendar = Calendar.getInstance();
        int hour   = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        android.app.TimePickerDialog tpd = new android.app.TimePickerDialog(this,
                (view, selectedHour, selectedMinute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);
                    editText.setText(time);
                }, hour, minute, true);
        tpd.show();
        // Paksa warna tombol OK/Batal agar terlihat
        tpd.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setTextColor(0xFF111111);
        tpd.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setTextColor(0xFF111111);
    }

    private void simpanKeFirestore() {
        String matkul = etMatkul.getText().toString();
        String ruangan = etRuangan.getText().toString();
        String hari = spinnerHari.getSelectedItem().toString();
        String mulai = etWaktuMulai.getText().toString();
        String selesai = etWaktuSelesai.getText().toString();

        // Cek pengingat yang dipilih
        String pengingat = "10";
        int selectedRb = rgPengingat.getCheckedRadioButtonId();
        if (selectedRb == R.id.rb20) pengingat = "20";
        else if (selectedRb == R.id.rb30) pengingat = "30";

        if (matkul.isEmpty() || mulai.isEmpty()) {
            Toast.makeText(this, "Mata Kuliah dan Waktu Mulai harus diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String scheduleId = UUID.randomUUID().toString();

        Schedule schedule = new Schedule(scheduleId, matkul, ruangan, hari, mulai, selesai, pengingat);

        // PERBAIKAN: Jadikan integer yang bersifat 'final' di luar lambda
        final int finalOffset = Integer.parseInt(pengingat);

        db.collection("users").document(userId).collection("schedules").document(scheduleId)
                .set(schedule)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Jadwal berhasil disimpan!", Toast.LENGTH_SHORT).show();

                    // Jadwalkan alarm berulang mingguan yang sadar hari
                    int notifId = scheduleId.hashCode();
                    String title = "Kelas Segera Mulai!";
                    String message = "Kelas " + matkul + " di " + ruangan + " mulai " + finalOffset + " menit lagi.";

                    AlarmHelper.setWeeklyScheduleAlarm(this, hari, mulai, finalOffset, title, message, notifId);

                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Gagal menyimpan: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}