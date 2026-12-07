package com.example.class_report;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private TextView tvAcademicInfo;
    private TextView tvAcademicStatus;

    private MaterialCardView cardMyProfile;
    private MaterialCardView cardChangePassword;

    private LinearLayout layoutSemesters;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private String careerId = "";
    private String careerName = "";
    private String modality = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvWelcome = findViewById(R.id.tvWelcome);
        tvAcademicInfo = findViewById(R.id.tvAcademicInfo);
        tvAcademicStatus = findViewById(R.id.tvAcademicStatus);

        cardMyProfile = findViewById(R.id.cardMyProfile);
        cardChangePassword = findViewById(R.id.cardChangePassword);

        layoutSemesters = findViewById(R.id.layoutSemesters);

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            startActivity(new Intent(HomeActivity.this, MainActivity.class));
            finish();
            return;
        }

        loadUserProfile(user.getUid());

        cardMyProfile.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        cardChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
            intent.putExtra("open_change_password", true);
            startActivity(intent);
        });
    }

    private void loadUserProfile(String uid) {

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        tvWelcome.setText("¡Bienvenido a Class Report!");
                        tvAcademicInfo.setText("No se encontró información académica.");
                        tvAcademicStatus.setText("Completa tu perfil para continuar.");
                        return;
                    }

                    String firstName = document.getString("firstName");

                    if (firstName != null && !firstName.trim().isEmpty()) {
                        tvWelcome.setText("¡Bienvenido, " + firstName + "!");
                    } else {
                        tvWelcome.setText("¡Bienvenido a Class Report!");
                    }

                    careerId = document.getString("careerId") != null
                            ? document.getString("careerId") : "";

                    careerName = document.getString("career") != null
                            ? document.getString("career") : "";

                    modality = document.getString("modality") != null
                            ? document.getString("modality") : "";

                    tvAcademicInfo.setText(
                            !careerName.isEmpty()
                                    ? careerName
                                    : "Carrera no registrada"
                    );

                    if (!modality.isEmpty()) {
                        tvAcademicStatus.setText("Modalidad: " + modality);
                    } else {
                        tvAcademicStatus.setText("Modalidad no registrada");
                    }

                    if (!careerId.isEmpty()) {
                        loadSemesters();
                    } else {
                        tvAcademicStatus.setText(
                                "No se encontró el identificador de tu carrera."
                        );
                    }
                })
                .addOnFailureListener(e -> {
                    tvWelcome.setText("¡Bienvenido a Class Report!");
                    tvAcademicInfo.setText(
                            "No se pudo cargar tu información académica."
                    );
                    tvAcademicStatus.setText(
                            "Comprueba tu conexión e inténtalo nuevamente."
                    );
                });
    }

    private void loadSemesters() {

        layoutSemesters.removeAllViews();

        TextView loading = new TextView(this);
        loading.setText("Cargando semestres...");
        loading.setTextSize(16);
        loading.setTextColor(Color.LTGRAY);

        layoutSemesters.addView(loading);

        db.collection("careers")
                .document(careerId)
                .collection("semesters")
                .orderBy("number")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    layoutSemesters.removeAllViews();

                    if (querySnapshot.isEmpty()) {
                        showSemesterMessage(
                                "No hay semestres registrados para esta carrera."
                        );
                        return;
                    }

                    for (DocumentSnapshot document : querySnapshot) {

                        String semesterId = document.getId();

                        String semesterName = document.getString("name");

                        if (semesterName == null) {
                            semesterName = semesterId.replace("_", " ");
                        }

                        createSemesterCard(semesterId, semesterName);
                    }
                })
                .addOnFailureListener(e -> {

                    layoutSemesters.removeAllViews();

                    showSemesterMessage(
                            "No se pudieron cargar los semestres."
                    );
                });
    }

    private void createSemesterCard(
            String semesterId,
            String semesterName
    ) {

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(14));

        card.setLayoutParams(cardParams);
        card.setCardBackgroundColor(Color.rgb(21, 21, 21));
        card.setStrokeColor(Color.rgb(48, 48, 48));
        card.setStrokeWidth(dp(1));
        card.setRadius(dp(16));
        card.setCardElevation(0);
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(20));

        TextView name = new TextView(this);
        name.setText(semesterName);
        name.setTextColor(Color.WHITE);
        name.setTextSize(19);
        name.setTypeface(null, Typeface.BOLD);

        name.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(Color.WHITE);
        arrow.setTextSize(30);

        content.addView(name);
        content.addView(arrow);

        card.addView(content);
        layoutSemesters.addView(card);

        card.setOnClickListener(v ->
                loadSubjects(semesterId, semesterName)
        );
    }

    private void loadSubjects(
            String semesterId,
            String semesterName
    ) {

        db.collection("careers")
                .document(careerId)
                .collection("semesters")
                .document(semesterId)
                .collection("subjects")
                .orderBy("order")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (querySnapshot.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle(semesterName)
                                .setMessage(
                                        "Todavía no hay materias registradas en este semestre."
                                )
                                .setPositiveButton("Aceptar", null)
                                .show();
                        return;
                    }

                    List<DocumentSnapshot> subjectDocuments =
                            new ArrayList<>();

                    List<String> subjects = new ArrayList<>();

                    for (DocumentSnapshot document : querySnapshot) {

                        String subjectName = document.getString("name");

                        if (subjectName != null
                                && !subjectName.trim().isEmpty()) {

                            subjects.add(subjectName);
                            subjectDocuments.add(document);
                        }
                    }

                    if (subjects.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle(semesterName)
                                .setMessage(
                                        "No se encontraron nombres de materias."
                                )
                                .setPositiveButton("Aceptar", null)
                                .show();
                        return;
                    }

                    String[] subjectArray = subjects.toArray(new String[0]);

                    new AlertDialog.Builder(this)
                            .setTitle(semesterName)
                            .setItems(subjectArray, (dialog, which) -> {

                                DocumentSnapshot selectedSubject =
                                        subjectDocuments.get(which);

                                Intent intent = new Intent(
                                        HomeActivity.this,
                                        SubjectActivity.class
                                );

                                intent.putExtra(
                                        "subjectName",
                                        subjectArray[which]
                                );

                                intent.putExtra(
                                        "subjectId",
                                        selectedSubject.getId()
                                );

                                intent.putExtra(
                                        "semesterId",
                                        semesterId
                                );

                                intent.putExtra(
                                        "semesterName",
                                        semesterName
                                );

                                intent.putExtra(
                                        "careerId",
                                        careerId
                                );

                                startActivity(intent);
                            })
                            .setPositiveButton("Cerrar", null)
                            .show();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "No se pudieron cargar las materias.",
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void showSemesterMessage(String message) {

        TextView textView = new TextView(this);
        textView.setText(message);
        textView.setTextColor(Color.LTGRAY);
        textView.setTextSize(15);

        textView.setPadding(
                dp(8),
                dp(12),
                dp(8),
                dp(12)
        );

        layoutSemesters.addView(textView);
    }

    private int dp(int value) {
        return (int) (
                value * getResources().getDisplayMetrics().density
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        FirebaseUser user = mAuth.getCurrentUser();

        if (user != null && tvWelcome != null) {
            loadUserProfile(user.getUid());
        }
    }
}