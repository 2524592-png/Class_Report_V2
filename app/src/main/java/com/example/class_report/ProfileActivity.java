package com.example.class_report;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "CLASS_REPORT";

    private EditText etFirstName, etLastName, etUsername;
    private EditText etProfileEmail;

    private Spinner spInstitution, spModality, spCareer;

    private TextView tvModality;
    private TextView tvCareerSaved;

    private Button btnSaveProfile;
    private Button btnSelectPhoto;
    private Button btnChangePassword;

    private ImageView ivProfilePhoto;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private boolean profileWasCompleted = false;
    private boolean loadingProfile = false;

    private String savedProfilePhotoUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // =====================================
        // CONECTAR ELEMENTOS
        // =====================================

        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etUsername = findViewById(R.id.etUsername);
        etProfileEmail = findViewById(R.id.etProfileEmail);

        spInstitution = findViewById(R.id.spInstitution);
        spModality = findViewById(R.id.spModality);
        spCareer = findViewById(R.id.spCareer);

        tvModality = findViewById(R.id.tvModality);
        tvCareerSaved = findViewById(R.id.tvCareerSaved);

        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnSelectPhoto = findViewById(R.id.btnSelectPhoto);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);

        // =====================================
        // VERIFICAR SESIÓN
        // =====================================

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Debes iniciar sesión primero",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        etProfileEmail.setText(user.getEmail());

        // =====================================
        // BOTÓN PARA REGRESAR
        // =====================================

        TextView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> {

            if (profileWasCompleted) {

                finish();

            } else {

                mAuth.signOut();

                Intent intent = new Intent(
                        ProfileActivity.this,
                        MainActivity.class
                );

                intent.setFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                );

                startActivity(intent);
                finish();
            }
        });

        // =====================================
        // CONFIGURAR ESTADO INICIAL
        // =====================================

        spCareer.setEnabled(false);
        tvCareerSaved.setVisibility(View.GONE);

        // =====================================
        // CAMBIO DE INSTITUCIÓN
        // =====================================

        spInstitution.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        if (loadingProfile) {
                            return;
                        }

                        updateCareerAvailability();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        spCareer.setEnabled(false);
                    }
                }
        );

        // =====================================
        // CAMBIO DE MODALIDAD
        // =====================================

        spModality.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        if (loadingProfile) {
                            return;
                        }

                        updateCareerOptions();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        spCareer.setEnabled(false);
                    }
                }
        );

        // =====================================
        // BOTONES
        // =====================================

        btnSaveProfile.setOnClickListener(v -> saveProfile());

        btnSelectPhoto.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "La selección de foto estará disponible próximamente",
                        Toast.LENGTH_SHORT
                ).show()
        );

        btnChangePassword.setOnClickListener(
                v -> showChangePasswordDialog()
        );

        // =====================================
        // CARGAR PERFIL
        // =====================================

        loadProfile(user.getUid());

        if (getIntent().getBooleanExtra("open_change_password", false)) {
            showChangePasswordDialog();
        }
    }

    // =====================================
    // ACTUALIZAR DISPONIBILIDAD DE CARRERA
    // =====================================

    private void updateCareerAvailability() {

        boolean isCesba =
                spInstitution.getSelectedItemPosition() == 1;

        tvModality.setVisibility(
                isCesba ? View.VISIBLE : View.GONE
        );

        spModality.setVisibility(
                isCesba ? View.VISIBLE : View.GONE
        );

        if (isCesba) {

            updateCareerOptions();

        } else {

            spCareer.setSelection(0);
            spCareer.setEnabled(false);

            tvCareerSaved.setVisibility(View.GONE);
        }
    }

    // =====================================
    // ACTUALIZAR OPCIONES DE CARRERA
    // SEGÚN LA MODALIDAD
    // =====================================

    private void updateCareerOptions() {

        int modalityPosition =
                spModality.getSelectedItemPosition();

        int careerArray;

        if (modalityPosition == 1) {

            // Escolarizada.
            careerArray = R.array.career_escolarizada_options;

        } else if (modalityPosition == 2) {

            // Ejecutiva.
            careerArray = R.array.career_ejecutiva_options;

        } else {

            spCareer.setEnabled(false);
            return;
        }

        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        careerArray,
                        android.R.layout.simple_spinner_item
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spCareer.setAdapter(adapter);
        spCareer.setEnabled(true);
    }

    // =====================================
    // MOSTRAR CARRERA GUARDADA
    // =====================================

    private void showSavedCareer(String career) {

        if (TextUtils.isEmpty(career)) {
            return;
        }

        tvCareerSaved.setText(career);

        tvCareerSaved.setVisibility(View.VISIBLE);
        spCareer.setVisibility(View.GONE);
    }

    // =====================================
    // CARGAR PERFIL DESDE FIRESTORE
    // =====================================

    private void loadProfile(String uid) {

        loadingProfile = true;

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    Log.d(TAG, "Perfil cargado uid=" + uid
                            + " | existe=" + document.exists());

                    if (document.exists()) {

                        profileWasCompleted = Boolean.TRUE.equals(
                                document.getBoolean("profileCompleted")
                        );

                        etFirstName.setText(
                                document.getString("firstName")
                        );

                        etLastName.setText(
                                document.getString("lastName")
                        );

                        etUsername.setText(
                                document.getString("username")
                        );

                        savedProfilePhotoUrl =
                                document.getString("profilePhotoUrl") != null
                                        ? document.getString("profilePhotoUrl")
                                        : "";

                        // Recuperar institución.
                        selectSpinnerItem(
                                spInstitution,
                                document.getString("institution")
                        );

                        // Actualizar las opciones según institución.
                        updateCareerAvailability();

                        // Recuperar modalidad.
                        selectSpinnerItem(
                                spModality,
                                document.getString("modality")
                        );

                        // Actualizar carreras según modalidad.
                        updateCareerOptions();

                        // Recuperar carrera.
                        String savedCareer =
                                document.getString("career");

                        selectSpinnerItem(
                                spCareer,
                                savedCareer
                        );

                        // Si el perfil ya estaba completo,
                        // mostrar la carrera como texto fijo.
                        if (profileWasCompleted) {

                            showSavedCareer(savedCareer);

                            spModality.setEnabled(false);
                            spInstitution.setEnabled(false);

                        } else {

                            spCareer.setVisibility(View.VISIBLE);
                            tvCareerSaved.setVisibility(View.GONE);
                        }

                    } else {

                        profileWasCompleted = false;
                    }

                    loadingProfile = false;

                })
                .addOnFailureListener(e -> {

                    loadingProfile = false;

                    Log.e(TAG, "Error recuperando el perfil", e);

                    Toast.makeText(
                            this,
                            "No se pudo recuperar tu perfil: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =====================================
    // SELECCIONAR OPCIÓN EN SPINNER
    // =====================================

    private void selectSpinnerItem(
            Spinner spinner,
            String value
    ) {

        if (value == null) {
            return;
        }

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i)
                    .toString()
                    .equalsIgnoreCase(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }

    // =====================================
    // GUARDAR PERFIL
    // =====================================

    private void saveProfile() {

        String firstName =
                etFirstName.getText().toString().trim();

        String lastName =
                etLastName.getText().toString().trim();

        String username =
                etUsername.getText().toString().trim();

        String email =
                etProfileEmail.getText().toString().trim();

        // Validar nombre.
        if (TextUtils.isEmpty(firstName)) {

            etFirstName.setError("Ingresa tu nombre");
            etFirstName.requestFocus();
            return;
        }

        // Validar apellidos.
        if (TextUtils.isEmpty(lastName)) {

            etLastName.setError("Ingresa tus apellidos");
            etLastName.requestFocus();
            return;
        }

        // Validar nombre de usuario.
        if (!username.matches("^[a-zA-Z0-9_]{3,20}$")) {

            etUsername.setError(
                    "Usa de 3 a 20 caracteres: letras, números o _"
            );

            etUsername.requestFocus();
            return;
        }

        // Validar correo.
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            Toast.makeText(
                    this,
                    "El correo electrónico no es válido",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // =====================================
        // VALIDAR INSTITUCIÓN
        // =====================================

        if (spInstitution.getSelectedItemPosition() == 0) {

            Toast.makeText(
                    this,
                    "Selecciona tu institución",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String institution =
                spInstitution.getSelectedItem().toString();

        String modality = "";
        String career = "";
        String careerId = "";

        // =====================================
        // VALIDAR MODALIDAD Y CARRERA
        // =====================================

        if (institution.equals("CESBA")) {

            if (spModality.getSelectedItemPosition() == 0) {

                Toast.makeText(
                        this,
                        "Selecciona tu modalidad",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            modality =
                    spModality.getSelectedItem().toString();

            // Si ya existe un perfil completo,
            // recuperar la carrera del texto fijo.
            if (profileWasCompleted) {

                career = tvCareerSaved.getText().toString().trim();

            } else {

                if (spCareer.getSelectedItemPosition() == 0) {

                    Toast.makeText(
                            this,
                            "Selecciona tu carrera",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                career =
                        spCareer.getSelectedItem().toString();
            }

            // Relacionar modalidad con ID de Firestore.
            if (modality.equals("Escolarizada")) {

                careerId = "lic_ingenieria_sistemas";

            } else if (modality.equals("Ejecutiva")) {

                careerId = "lic_sistemas_computacionales";
            }

            if (TextUtils.isEmpty(career)
                    || TextUtils.isEmpty(careerId)) {

                Toast.makeText(
                        this,
                        "No se pudo determinar tu carrera",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }
        }

        // =====================================
        // VERIFICAR SESIÓN
        // =====================================

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Tu sesión ha expirado",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String uid = user.getUid();

        String usernameLower =
                username.toLowerCase(Locale.ROOT);

        DocumentReference userRef =
                db.collection("users").document(uid);

        DocumentReference usernameRef =
                db.collection("usernames").document(usernameLower);

        String finalCareer = career;
        String finalModality = modality;
        String finalCareerId = careerId;

        btnSaveProfile.setEnabled(false);

        // =====================================
        // GUARDAR MEDIANTE TRANSACCIÓN
        // =====================================

        db.runTransaction(transaction -> {

            DocumentSnapshot currentProfile =
                    transaction.get(userRef);

            String oldUsernameLower = "";

            if (currentProfile.exists()
                    && currentProfile.getString("usernameLower") != null) {

                oldUsernameLower =
                        currentProfile.getString("usernameLower");
            }

            DocumentReference oldUsernameRef = null;
            DocumentSnapshot oldUsernameSnapshot = null;

            if (!oldUsernameLower.isEmpty()) {

                oldUsernameRef = db.collection("usernames")
                        .document(oldUsernameLower);

                oldUsernameSnapshot =
                        transaction.get(oldUsernameRef);
            }

            DocumentSnapshot newUsernameSnapshot =
                    transaction.get(usernameRef);

            if (newUsernameSnapshot.exists()) {

                String existingUid =
                        newUsernameSnapshot.getString("uid");

                if (existingUid == null || !existingUid.equals(uid)) {
                    return false;
                }
            }

            // =====================================
            // DATOS DEL PERFIL
            // =====================================

            Map<String, Object> profile = new HashMap<>();

            profile.put("uid", uid);
            profile.put("firstName", firstName);
            profile.put("lastName", lastName);
            profile.put("username", username);
            profile.put("usernameLower", usernameLower);
            profile.put("email", email);
            profile.put("institution", institution);

            profile.put("modality", finalModality);
            profile.put("career", finalCareer);
            profile.put("careerId", finalCareerId);

            profile.put("profilePhotoUrl", savedProfilePhotoUrl);
            profile.put("profileCompleted", true);

            if (!currentProfile.exists()) {

                profile.put(
                        "createdAt",
                        FieldValue.serverTimestamp()
                );
            }

            transaction.set(
                    userRef,
                    profile,
                    SetOptions.merge()
            );

            // =====================================
            // LIBERAR USERNAME ANTERIOR
            // =====================================

            if (!oldUsernameLower.isEmpty()
                    && !oldUsernameLower.equals(usernameLower)
                    && oldUsernameSnapshot != null
                    && oldUsernameSnapshot.exists()) {

                String oldUid =
                        oldUsernameSnapshot.getString("uid");

                if (uid.equals(oldUid)) {
                    transaction.delete(oldUsernameRef);
                }
            }

            // =====================================
            // RESERVAR NUEVO USERNAME
            // =====================================

            Map<String, Object> usernameData = new HashMap<>();

            usernameData.put("uid", uid);
            usernameData.put("username", username);

            transaction.set(usernameRef, usernameData);

            return true;

        }).addOnCompleteListener(task -> {

            btnSaveProfile.setEnabled(true);

            if (task.isSuccessful()) {

                Boolean saved = task.getResult();

                if (Boolean.TRUE.equals(saved)) {

                    Log.d(TAG, "Perfil guardado OK uid=" + uid);

                    Toast.makeText(
                            this,
                            "¡Perfil guardado correctamente!",
                            Toast.LENGTH_LONG
                    ).show();

                    if (profileWasCompleted) {

                        finish();

                    } else {

                        Intent intent = new Intent(
                                ProfileActivity.this,
                                HomeActivity.class
                        );

                        startActivity(intent);
                        finish();
                    }

                } else {

                    etUsername.setError(
                            "Este nombre de usuario ya está ocupado"
                    );

                    etUsername.requestFocus();

                    Toast.makeText(
                            this,
                            "Ese nombre de usuario ya está ocupado",
                            Toast.LENGTH_LONG
                    ).show();
                }

            } else {

                String error = task.getException() != null
                        ? task.getException().getMessage()
                        : "Error desconocido";

                Log.e(
                        TAG,
                        "Error al guardar el perfil",
                        task.getException()
                );

                Toast.makeText(
                        this,
                        "Error al guardar: " + error,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // =====================================
    // DIÁLOGO PARA CAMBIAR CONTRASEÑA
    // =====================================

    private void showChangePasswordDialog() {

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null || user.getEmail() == null) {

            Toast.makeText(
                    this,
                    "No se encontró una sesión activa",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        EditText etCurrentPassword = new EditText(this);
        etCurrentPassword.setHint("Contraseña actual");

        etCurrentPassword.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        EditText etNewPassword = new EditText(this);
        etNewPassword.setHint("Nueva contraseña");

        etNewPassword.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        EditText etConfirmPassword = new EditText(this);
        etConfirmPassword.setHint("Confirmar nueva contraseña");

        etConfirmPassword.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                20 * getResources().getDisplayMetrics().density
        );

        layout.setPadding(padding, 0, padding, 0);

        layout.addView(etCurrentPassword);
        layout.addView(etNewPassword);
        layout.addView(etConfirmPassword);

        new AlertDialog.Builder(this)
                .setTitle("Cambiar contraseña")
                .setMessage(
                        "Por seguridad, confirma tu contraseña actual."
                )
                .setView(layout)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Cambiar", (dialog, which) -> {

                    String currentPassword =
                            etCurrentPassword.getText().toString();

                    String newPassword =
                            etNewPassword.getText().toString();

                    String confirmPassword =
                            etConfirmPassword.getText().toString();

                    if (TextUtils.isEmpty(currentPassword)
                            || TextUtils.isEmpty(newPassword)
                            || TextUtils.isEmpty(confirmPassword)) {

                        Toast.makeText(
                                this,
                                "Completa todos los campos",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (newPassword.length() < 6) {

                        Toast.makeText(
                                this,
                                "La nueva contraseña debe tener al menos 6 caracteres",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (!newPassword.equals(confirmPassword)) {

                        Toast.makeText(
                                this,
                                "Las contraseñas nuevas no coinciden",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (currentPassword.equals(newPassword)) {

                        Toast.makeText(
                                this,
                                "La nueva contraseña debe ser diferente",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    changePassword(
                            user,
                            currentPassword,
                            newPassword
                    );
                })
                .show();
    }

    // =====================================
    // CAMBIAR CONTRASEÑA EN FIREBASE AUTH
    // =====================================

    private void changePassword(
            FirebaseUser user,
            String currentPassword,
            String newPassword
    ) {

        if (user.getEmail() == null) {
            return;
        }

        btnChangePassword.setEnabled(false);

        AuthCredential credential =
                EmailAuthProvider.getCredential(
                        user.getEmail(),
                        currentPassword
                );

        user.reauthenticate(credential)
                .addOnCompleteListener(reauthTask -> {

                    if (!reauthTask.isSuccessful()) {

                        btnChangePassword.setEnabled(true);

                        Toast.makeText(
                                this,
                                "La contraseña actual es incorrecta "
                                        + "o no se pudo verificar.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    user.updatePassword(newPassword)
                            .addOnCompleteListener(updateTask -> {

                                btnChangePassword.setEnabled(true);

                                if (updateTask.isSuccessful()) {

                                    Toast.makeText(
                                            this,
                                            "¡Tu contraseña se cambió correctamente!",
                                            Toast.LENGTH_LONG
                                    ).show();

                                } else {

                                    Toast.makeText(
                                            this,
                                            "No se pudo cambiar la contraseña. "
                                                    + "Inténtalo nuevamente.",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                });
    }
}