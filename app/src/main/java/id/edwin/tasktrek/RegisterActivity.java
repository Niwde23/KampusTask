package id.edwin.tasktrek;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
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
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etPassword;
    private Button btnRegister;
    private TextView tvGoToLogin, tabLogin, tabRegister;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Handle status bar insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        etUsername  = findViewById(R.id.etRegUsername);
        etEmail     = findViewById(R.id.etRegEmail);
        etPassword  = findViewById(R.id.etRegPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
        tabLogin    = findViewById(R.id.tabLogin);
        tabRegister = findViewById(R.id.tabRegister);

        // Tab switcher: Log In → go to LoginActivity
        tabLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });

        // "Masuk di sini" footer link
        tvGoToLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });

        // Clay animation on button
        LoginActivity.applyClayAnimation(btnRegister);
        LoginActivity.applyClayAnimation(tvGoToLogin);

        btnRegister.setOnClickListener(v -> createAccount());
    }

    private void createAccount() {
        String username = etUsername.getText().toString().trim();
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username)) { etUsername.setError("Username tidak boleh kosong"); return; }
        if (TextUtils.isEmpty(email))    { etEmail.setError("Email tidak boleh kosong"); return; }
        if (TextUtils.isEmpty(password)) { etPassword.setError("Password tidak boleh kosong"); return; }
        if (password.length() < 6)       { etPassword.setError("Password minimal 6 karakter"); return; }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Save username to Firestore
                            Map<String, Object> data = new HashMap<>();
                            data.put("username", username);
                            data.put("email", email);
                            db.collection("users").document(user.getUid())
                                    .collection("profile").document("data")
                                    .set(data);
                        }
                        mAuth.signOut();
                        Toast.makeText(this, "Pendaftaran Berhasil! Silakan Login. 🎉",
                                Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                        finish();
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage()
                                : "Pendaftaran gagal";
                        Toast.makeText(this, "Gagal: " + msg, Toast.LENGTH_LONG).show();
                    }
                });
    }
}