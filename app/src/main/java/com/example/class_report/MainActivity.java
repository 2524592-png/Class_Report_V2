package com.example.class_report;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvGoToRegister, tvForgotPassword;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // CONFIGURAR FIREBASE APP CHECK PARA PRUEBAS
        FirebaseApp.initializeApp(this);

        if (BuildConfig.DEBUG) {
            FirebaseAppCheck firebaseAppCheck =
                    FirebaseAppCheck.getInstance();

            firebaseAppCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
            );
        }

        // INICIALIZAR SERVICIOS DE FIREBASE
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> loginUser());

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });

        tvForgotPassword.setOnClickListener(
                v -> showPasswordRecoveryDialog()
        );
    }

    // INICIAR SESIÓN
    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Ingresa tu correo electrónico");
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Ingresa tu contraseña");
            etPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "¡Bienvenido!",
                                Toast.LENGTH_SHORT
                        ).show();

                        checkUserProfile();

                    } else {

                        btnLogin.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Error desconocido";

                        Toast.makeText(
                                this,
                                "No se pudo iniciar sesión: " + error,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // COMPROBAR SI EL PERFIL YA ESTÁ COMPLETO
    private void checkUserProfile() {

        if (mAuth.getCurrentUser() == null) {
            btnLogin.setEnabled(true);
            return;
        }

        String uid = mAuth.getCurrentUser().getUid();

        Log.d("CLASS_REPORT", "UID AL INICIAR SESIÓN: " + uid);

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    boolean profileCompleted =
                            document.exists()
                                    && Boolean.TRUE.equals(
                                    document.getBoolean("profileCompleted")
                            );

                    Log.d(
                            "CLASS_REPORT",
                            "UID: " + uid
                                    + " | Documento existe: " + document.exists()
                                    + " | Perfil completo: " + profileCompleted
                    );

                    if (profileCompleted) {
                        openHome();
                    } else {
                        openProfile();
                    }
                })
                .addOnFailureListener(e -> {

                    btnLogin.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Error al consultar Firestore: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    Log.e("CLASS_REPORT", "Error consultando el perfil", e);
                });
    }

    // ABRIR PERFIL
    private void openProfile() {

        Intent intent = new Intent(
                MainActivity.this,
                ProfileActivity.class
        );

        startActivity(intent);
        finish();
    }

    // ABRIR PANTALLA PRINCIPAL
    private void openHome() {

        Intent intent = new Intent(
                MainActivity.this,
                HomeActivity.class
        );

        startActivity(intent);
        finish();
    }

    // DIÁLOGO PARA RECUPERAR CONTRASEÑA
    private void showPasswordRecoveryDialog() {

        String currentEmail = etEmail.getText().toString().trim();

        if (!TextUtils.isEmpty(currentEmail)) {
            sendPasswordReset(currentEmail);
            return;
        }

        EditText inputEmail = new EditText(this);
        inputEmail.setHint("Correo electrónico");

        inputEmail.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        new AlertDialog.Builder(this)
                .setTitle("Recuperar contraseña")
                .setMessage(
                        "Escribe el correo electrónico asociado a tu cuenta."
                )
                .setView(inputEmail)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Enviar correo", (dialog, which) -> {

                    String email = inputEmail.getText()
                            .toString()
                            .trim();

                    if (TextUtils.isEmpty(email)) {

                        Toast.makeText(
                                this,
                                "Escribe tu correo electrónico",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    sendPasswordReset(email);
                })
                .show();
    }

    // ENVIAR CORREO DE RECUPERACIÓN
    private void sendPasswordReset(String email) {

        mAuth.setLanguageCode("es");

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Si existe una cuenta asociada, " +
                                        "recibirás un correo con las " +
                                        "instrucciones para restablecer " +
                                        "tu contraseña.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        Toast.makeText(
                                this,
                                "No fue posible procesar la solicitud. " +
                                        "Inténtalo más tarde.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}