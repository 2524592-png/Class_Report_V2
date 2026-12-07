package com.example.class_report;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etRegEmail, etRegPassword;
    private Button btnRegister;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();

        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPassword = findViewById(R.id.etRegPassword);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {

        String email = etRegEmail.getText().toString().trim();
        String password = etRegPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this,
                    "Por favor llena todos los campos",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this,
                    "La contraseña debe tener al menos 6 caracteres",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        if (mAuth.getCurrentUser() == null) {
                            btnRegister.setEnabled(true);

                            Toast.makeText(this,
                                    "No se pudo obtener la cuenta creada",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        Toast.makeText(this,
                                "¡Cuenta creada! Ahora completa tu perfil.",
                                Toast.LENGTH_LONG).show();

                        // Abrir directamente la pantalla de perfil
                        Intent intent = new Intent(
                                RegisterActivity.this,
                                ProfileActivity.class
                        );

                        intent.putExtra("require_profile", true);

                        startActivity(intent);
                        finish();

                    } else {

                        btnRegister.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Error desconocido";

                        Toast.makeText(this,
                                "Error en el registro: " + error,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}