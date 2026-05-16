package id.edwin.tasktrek;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvGoToRegister, tabRegister;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Handle status bar insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });



        mAuth = FirebaseAuth.getInstance();

        etEmail        = findViewById(R.id.etLoginEmail);
        etPassword     = findViewById(R.id.etLoginPassword);
        btnLogin       = findViewById(R.id.btnLogin);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        tabRegister    = findViewById(R.id.tabRegister);

        applyClayAnimation(btnLogin);
        applyClayAnimation(tvGoToRegister);

        // Tab "Register" → pindah ke RegisterActivity
        tabRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            // Tidak finish() agar back button kembali ke Login
        });

        // Footer link juga ke Register
        tvGoToRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));

        btnLogin.setOnClickListener(v -> loginUser());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Cek apakah user sudah melihat onboarding
        android.content.SharedPreferences prefs =
                getSharedPreferences("tasktrek_prefs", MODE_PRIVATE);
        if (!prefs.getBoolean("onboarding_done", false)) {
            startActivity(new android.content.Intent(LoginActivity.this, OnboardingActivity.class));
            finish();
            return;
        }
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        }
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) { etEmail.setError("Email harus diisi"); return; }
        if (TextUtils.isEmpty(password)) { etPassword.setError("Password harus diisi"); return; }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Login Berhasil! 🎉", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, "Login Gagal: Periksa Email/Password", Toast.LENGTH_LONG).show();
                    }
                });
    }

    /** Animasi clay: scale turun saat ditekan, bounce balik saat dilepas (Refined Motion) */
    public static void applyClayAnimation(View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(50).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(150)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.2f))
                            .start();
                    break;
            }
            return false; // Biarkan click listener tetap berjalan
        });
    }
}