package com.example.class_report;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;

public class SubjectActivity extends AppCompatActivity {

    private TextView tvSubjectName;
    private TextView tvSemesterName;
    private TextView tvEmptyMaterials;

    private Button btnTakePhoto;
    private Button btnChoosePhoto;
    private Button btnShowAll;
    private Button btnShowFavorites;

    private GridLayout layoutMaterials;

    private String uid;
    private String subjectId;
    private String semesterId;
    private String careerId;

    private File subjectFolder;
    private File pendingPhoto;

    private boolean showingFavorites = false;

    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subject);

        tvSubjectName = findViewById(R.id.tvSubjectName);
        tvSemesterName = findViewById(R.id.tvSemesterName);
        tvEmptyMaterials = findViewById(R.id.tvEmptyMaterials);

        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnChoosePhoto = findViewById(R.id.btnChoosePhoto);

        btnShowAll = findViewById(R.id.btnShowAll);
        btnShowFavorites = findViewById(R.id.btnShowFavorites);

        layoutMaterials = findViewById(R.id.layoutMaterials);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        uid = user.getUid();

        String subjectName = getIntent().getStringExtra("subjectName");
        subjectId = getIntent().getStringExtra("subjectId");

        String semesterName = getIntent().getStringExtra("semesterName");
        semesterId = getIntent().getStringExtra("semesterId");

        careerId = getIntent().getStringExtra("careerId");

        tvSubjectName.setText(
                subjectName != null ? subjectName : "Materia"
        );

        tvSemesterName.setText(
                semesterName != null ? semesterName : "Semestre"
        );

        subjectFolder = new File(
                getFilesDir(),
                "materiales/"
                        + safeId(uid) + "/"
                        + safeId(careerId) + "/"
                        + safeId(semesterId) + "/"
                        + safeId(subjectId)
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        saveGalleryPhoto(uri);
                    }
                }
        );

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {

                    if (success && pendingPhoto != null
                            && pendingPhoto.exists()) {

                        showPhotoPreview(pendingPhoto, true);

                    } else {

                        deletePendingPhoto();
                    }
                }
        );

        btnChoosePhoto.setOnClickListener(v ->
                galleryLauncher.launch("image/*")
        );

        btnTakePhoto.setOnClickListener(v ->
                takePhoto()
        );

        btnShowAll.setOnClickListener(v -> {

            showingFavorites = false;
            updateFilterButtons();
            loadMaterials();
        });

        btnShowFavorites.setOnClickListener(v -> {

            showingFavorites = true;
            updateFilterButtons();
            loadMaterials();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        updateFilterButtons();
        loadMaterials();
    }

    // =====================================
    // IDENTIFICADORES SEGUROS
    // =====================================

    private String safeId(String value) {
        return value != null ? value : "sin_identificador";
    }

    // =====================================
    // ACTUALIZAR BOTONES DE FILTRO
    // =====================================

    private void updateFilterButtons() {

        if (showingFavorites) {

            btnShowAll.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(51, 51, 51)
                    )
            );

            btnShowFavorites.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(103, 58, 183)
                    )
            );

        } else {

            btnShowAll.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(103, 58, 183)
                    )
            );

            btnShowFavorites.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(51, 51, 51)
                    )
            );
        }
    }

    // =====================================
    // TOMAR FOTOGRAFÍA
    // =====================================

    private void takePhoto() {

        try {

            if (!subjectFolder.exists() && !subjectFolder.mkdirs()) {
                throw new Exception("No se pudo crear la carpeta.");
            }

            String fileName = UUID.randomUUID() + ".jpg";

            pendingPhoto = new File(subjectFolder, fileName);

            Uri photoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pendingPhoto
            );

            cameraLauncher.launch(photoUri);

        } catch (Exception e) {

            deletePendingPhoto();

            Toast.makeText(
                    this,
                    "Error al abrir la cámara: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // =====================================
    // SELECCIONAR FOTOGRAFÍA DE GALERÍA
    // =====================================

    private void saveGalleryPhoto(Uri uri) {

        try {

            if (!subjectFolder.exists() && !subjectFolder.mkdirs()) {
                throw new Exception("No se pudo crear la carpeta.");
            }

            String fileName = UUID.randomUUID() + ".jpg";

            pendingPhoto = new File(subjectFolder, fileName);

            try (
                    InputStream input =
                            getContentResolver().openInputStream(uri);

                    FileOutputStream output =
                            new FileOutputStream(pendingPhoto)
            ) {

                if (input == null) {
                    throw new Exception("No se pudo leer la fotografía.");
                }

                byte[] buffer = new byte[8192];
                int length;

                while ((length = input.read(buffer)) != -1) {
                    output.write(buffer, 0, length);
                }
            }

            showPhotoPreview(pendingPhoto, false);

        } catch (Exception e) {

            deletePendingPhoto();

            Toast.makeText(
                    this,
                    "Error al seleccionar la fotografía: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // =====================================
    // VISTA PREVIA Y NOTA OPCIONAL
    // =====================================

    private void showPhotoPreview(File photoFile, boolean fromCamera) {

        if (photoFile == null || !photoFile.exists()) {
            return;
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(8));

        ImageView preview = new ImageView(this);

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(260)
                );

        preview.setLayoutParams(imageParams);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(Color.BLACK);

        Bitmap bitmap = decodeOrientedBitmap(
                photoFile.getAbsolutePath(),
                1000,
                1000
        );

        if (bitmap == null) {

            Toast.makeText(
                    this,
                    "No se pudo mostrar la fotografía.",
                    Toast.LENGTH_SHORT
            ).show();

            deletePendingPhoto();
            return;
        }

        preview.setImageBitmap(bitmap);

        TextView noteTitle = new TextView(this);
        noteTitle.setText("Nota (opcional)");
        noteTitle.setTextColor(Color.WHITE);
        noteTitle.setTextSize(16);
        noteTitle.setPadding(0, dp(18), 0, dp(5));

        EditText etNote = new EditText(this);
        etNote.setHint("Escribe algo que quieras recordar...");
        etNote.setTextColor(Color.WHITE);
        etNote.setHintTextColor(Color.GRAY);
        etNote.setTextSize(14);
        etNote.setGravity(Gravity.TOP);
        etNote.setMinLines(2);
        etNote.setMaxLines(4);
        etNote.setPadding(dp(12), dp(10), dp(12), dp(10));

        etNote.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(160, 110, 220)
                )
        );

        content.addView(preview);
        content.addView(noteTitle);
        content.addView(etNote);

        String changeText = fromCamera
                ? "Volver a tomar"
                : "Elegir otra";

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Vista previa")
                .setView(content)
                .setNegativeButton("Cancelar", null)
                .setNeutralButton(changeText, null)
                .setPositiveButton("Guardar", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String note = etNote.getText()
                                .toString()
                                .trim();

                        if (savePhotoNote(photoFile, note)) {

                            pendingPhoto = null;

                            Toast.makeText(
                                    this,
                                    "¡Fotografía guardada correctamente!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            dialog.dismiss();
                            loadMaterials();
                        }
                    });

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setOnClickListener(v -> {

                        dialog.dismiss();
                        deletePendingPhoto();
                    });

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {

                        dialog.dismiss();
                        deletePendingPhoto();

                        if (fromCamera) {
                            takePhoto();
                        } else {
                            galleryLauncher.launch("image/*");
                        }
                    });
        });

        dialog.setOnCancelListener(d ->
                deletePendingPhoto()
        );

        dialog.show();
    }

    // =====================================
    // GUARDAR NOTA
    // =====================================

    private boolean savePhotoNote(File photoFile, String note) {

        try {

            File noteFile = getNoteFile(photoFile);

            if (note.isEmpty()) {

                if (noteFile.exists() && !noteFile.delete()) {
                    throw new Exception("No se pudo eliminar la nota anterior.");
                }

            } else {

                try (
                        OutputStreamWriter writer =
                                new OutputStreamWriter(
                                        new FileOutputStream(noteFile),
                                        StandardCharsets.UTF_8
                                )
                ) {
                    writer.write(note);
                }
            }

            return true;

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "No se pudo guardar la nota: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            return false;
        }
    }

    private File getNoteFile(File photoFile) {

        return new File(
                photoFile.getParentFile(),
                photoFile.getName() + ".note"
        );
    }

    private String readPhotoNote(File photoFile) {

        File noteFile = getNoteFile(photoFile);

        if (!noteFile.exists()) {
            return "";
        }

        try (
                java.io.FileInputStream input =
                        new java.io.FileInputStream(noteFile)
        ) {

            java.io.ByteArrayOutputStream output =
                    new java.io.ByteArrayOutputStream();

            byte[] buffer = new byte[1024];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            return output.toString("UTF-8").trim();

        } catch (Exception e) {

            e.printStackTrace();
            return "";
        }
    }

    // =====================================
    // FAVORITOS
    // =====================================

    private File getFavoriteFile(File photoFile) {

        return new File(
                photoFile.getParentFile(),
                photoFile.getName() + ".favorite"
        );
    }

    private boolean isFavorite(File photoFile) {

        return getFavoriteFile(photoFile).exists();
    }

    private boolean toggleFavorite(File photoFile) {

        File favoriteFile = getFavoriteFile(photoFile);

        if (favoriteFile.exists()) {

            if (!favoriteFile.delete()) {
                Toast.makeText(
                        this,
                        "No se pudo quitar de favoritos.",
                        Toast.LENGTH_SHORT
                ).show();

                return false;
            }

            Toast.makeText(
                    this,
                    "Se quitó de favoritos.",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            try {

                if (!favoriteFile.createNewFile()) {
                    return false;
                }

                Toast.makeText(
                        this,
                        "¡Fotografía agregada a favoritos!",
                        Toast.LENGTH_SHORT
                ).show();

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "No se pudo guardar como favorita.",
                        Toast.LENGTH_SHORT
                ).show();

                return false;
            }
        }

        return true;
    }

    // =====================================
    // ELIMINAR FOTOGRAFÍA PENDIENTE
    // =====================================

    private void deletePendingPhoto() {

        if (pendingPhoto != null && pendingPhoto.exists()) {
            pendingPhoto.delete();
        }

        pendingPhoto = null;
    }

    // =====================================
    // CARGAR FOTOGRAFÍAS
    // =====================================

    private void loadMaterials() {

        layoutMaterials.removeAllViews();

        if (!subjectFolder.exists()) {

            showEmptyMessage();
            return;
        }

        File[] photos = subjectFolder.listFiles(file -> {

            String name = file.getName().toLowerCase(Locale.ROOT);

            return file.isFile()
                    && (name.endsWith(".jpg")
                    || name.endsWith(".jpeg")
                    || name.endsWith(".png")
                    || name.endsWith(".img"));
        });

        if (photos == null || photos.length == 0) {

            showEmptyMessage();
            return;
        }

        Arrays.sort(
                photos,
                (a, b) -> Long.compare(
                        b.lastModified(),
                        a.lastModified()
                )
        );

        List<File> visiblePhotos = new ArrayList<>();

        for (File photo : photos) {

            if (!showingFavorites || isFavorite(photo)) {
                visiblePhotos.add(photo);
            }
        }

        if (visiblePhotos.isEmpty()) {

            showEmptyMessage();
            return;
        }

        tvEmptyMaterials.setVisibility(View.GONE);

        for (File photo : visiblePhotos) {
            showPhotoThumbnail(photo);
        }
    }

    private void showEmptyMessage() {

        tvEmptyMaterials.setVisibility(View.VISIBLE);

        if (showingFavorites) {

            tvEmptyMaterials.setText(
                    "Todavía no tienes fotografías favoritas.\n\n"
                            + "Marca una fotografía con ⭐ para encontrarla aquí."
            );

        } else {

            tvEmptyMaterials.setText(
                    "Todavía no tienes materiales en esta materia.\n\n"
                            + "Aquí podrás organizar tus fotografías, apuntes y documentos."
            );
        }
    }

    // =====================================
    // MINIATURAS, FECHAS, NOTAS Y FAVORITOS
    // =====================================

    private void showPhotoThumbnail(File photoFile) {

        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(dp(3), dp(3), dp(3), dp(3));

        GridLayout.LayoutParams itemParams =
                new GridLayout.LayoutParams();

        itemParams.width = 0;
        itemParams.height = GridLayout.LayoutParams.WRAP_CONTENT;

        itemParams.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1f
        );

        itemParams.setMargins(dp(3), dp(5), dp(3), dp(5));

        item.setLayoutParams(itemParams);

        ImageView thumbnail = new ImageView(this);

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(105)
                );

        thumbnail.setLayoutParams(imageParams);
        thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);

        Bitmap bitmap = decodeOrientedBitmap(
                photoFile.getAbsolutePath(),
                300,
                300
        );

        if (bitmap != null) {
            thumbnail.setImageBitmap(bitmap);
        }

        LinearLayout informationRow = new LinearLayout(this);
        informationRow.setOrientation(LinearLayout.HORIZONTAL);
        informationRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView date = new TextView(this);

        SimpleDateFormat dateFormat = new SimpleDateFormat(
                "dd/MM/yyyy\nHH:mm",
                Locale.getDefault()
        );

        date.setText(
                dateFormat.format(new Date(photoFile.lastModified()))
        );

        date.setTextColor(Color.LTGRAY);
        date.setTextSize(11);
        date.setGravity(Gravity.CENTER_VERTICAL);
        date.setPadding(0, dp(5), 0, dp(5));

        LinearLayout.LayoutParams dateParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                );

        date.setLayoutParams(dateParams);

        informationRow.addView(date);

        // ETIQUETA DE NOTA
        String note = readPhotoNote(photoFile);

        if (!note.isEmpty()) {

            TextView noteLabel = new TextView(this);

            noteLabel.setText("📝");
            noteLabel.setTextColor(Color.rgb(190, 150, 255));
            noteLabel.setTextSize(12);
            noteLabel.setPadding(dp(2), dp(5), dp(2), dp(5));

            informationRow.addView(noteLabel);
        }

        // BOTÓN DE FAVORITOS
        TextView favoriteButton = new TextView(this);

        favoriteButton.setText(
                isFavorite(photoFile) ? "⭐" : "☆"
        );

        favoriteButton.setTextSize(20);
        favoriteButton.setGravity(Gravity.CENTER);
        favoriteButton.setPadding(
                dp(4),
                dp(2),
                dp(4),
                dp(2)
        );

        favoriteButton.setOnClickListener(v -> {

            if (toggleFavorite(photoFile)) {
                loadMaterials();
            }
        });

        informationRow.addView(favoriteButton);

        item.addView(thumbnail);
        item.addView(informationRow);

        thumbnail.setOnClickListener(v ->
                showFullPhoto(photoFile)
        );

        thumbnail.setOnLongClickListener(v -> {
            confirmDeletePhoto(photoFile);
            return true;
        });

        layoutMaterials.addView(item);
    }

    // =====================================
    // CORREGIR ORIENTACIÓN DE LA FOTOGRAFÍA
    // =====================================

    private Bitmap decodeOrientedBitmap(
            String path,
            int requestedWidth,
            int requestedHeight
    ) {

        BitmapFactory.Options options = new BitmapFactory.Options();

        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        options.inSampleSize = calculateSampleSize(
                options,
                requestedWidth,
                requestedHeight
        );

        options.inJustDecodeBounds = false;

        Bitmap bitmap = BitmapFactory.decodeFile(path, options);

        if (bitmap == null) {
            return null;
        }

        try {

            ExifInterface exif = new ExifInterface(path);

            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );

            Matrix matrix = new Matrix();

            switch (orientation) {

                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;

                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;

                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;

                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.preScale(-1, 1);
                    break;

                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.preScale(1, -1);
                    break;

                case ExifInterface.ORIENTATION_TRANSPOSE:
                    matrix.setRotate(90);
                    matrix.postScale(-1, 1);
                    break;

                case ExifInterface.ORIENTATION_TRANSVERSE:
                    matrix.setRotate(270);
                    matrix.postScale(-1, 1);
                    break;
            }

            if (!matrix.isIdentity()) {

                Bitmap rotated = Bitmap.createBitmap(
                        bitmap,
                        0,
                        0,
                        bitmap.getWidth(),
                        bitmap.getHeight(),
                        matrix,
                        true
                );

                bitmap.recycle();
                return rotated;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return bitmap;
    }

    // =====================================
    // ABRIR FOTOGRAFÍA Y MOSTRAR SU NOTA
    // =====================================

    private void showFullPhoto(File photoFile) {

        if (!photoFile.exists()) {
            return;
        }

        Bitmap bitmap = decodeOrientedBitmap(
                photoFile.getAbsolutePath(),
                getResources().getDisplayMetrics().widthPixels,
                getResources().getDisplayMetrics().heightPixels
        );

        if (bitmap == null) {

            Toast.makeText(
                    this,
                    "No se pudo abrir la fotografía.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Dialog dialog = new Dialog(
                this,
                android.R.style.Theme_Black_NoTitleBar_Fullscreen
        );

        android.widget.ScrollView scrollView =
                new android.widget.ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(Color.BLACK);
        content.setPadding(dp(12), dp(12), dp(12), dp(20));

        ImageView imageView = new ImageView(this);
        imageView.setImageBitmap(bitmap);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        int screenHeight = getResources()
                .getDisplayMetrics().heightPixels;

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (int) (screenHeight * 0.70)
                );

        imageView.setLayoutParams(imageParams);
        content.addView(imageView);

        String note = readPhotoNote(photoFile);

        if (!note.isEmpty()) {

            TextView noteTitle = new TextView(this);
            noteTitle.setText("📝 Nota");
            noteTitle.setTextColor(Color.rgb(190, 150, 255));
            noteTitle.setTextSize(18);
            noteTitle.setPadding(
                    dp(8), dp(15), dp(8), dp(8)
            );

            TextView noteContent = new TextView(this);
            noteContent.setText(note);
            noteContent.setTextColor(Color.WHITE);
            noteContent.setTextSize(16);
            noteContent.setPadding(
                    dp(8), dp(5), dp(8), dp(20)
            );

            content.addView(noteTitle);
            content.addView(noteContent);

        } else {

            TextView noNote = new TextView(this);
            noNote.setText("Esta fotografía no tiene ninguna nota.");
            noNote.setTextColor(Color.LTGRAY);
            noNote.setTextSize(14);
            noNote.setPadding(dp(8), dp(15), dp(8), dp(20));

            content.addView(noNote);
        }

        Button btnEditNote = new Button(this);

        btnEditNote.setText(
                note.isEmpty() ? "Agregar nota" : "Editar nota"
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.setMargins(
                dp(8), dp(10), dp(8), dp(10)
        );

        btnEditNote.setLayoutParams(buttonParams);
        content.addView(btnEditNote);

        btnEditNote.setOnClickListener(v ->
                showEditNoteDialog(photoFile, dialog)
        );

        // NUEVO BOTÓN DE TRANSCRIPCIÓN OCR

        Button btnTranscribe = new Button(this);

        btnTranscribe.setText("📝 Transcribir texto");

        btnTranscribe.setLayoutParams(buttonParams);
        content.addView(btnTranscribe);

        btnTranscribe.setOnClickListener(v ->
                transcribePhoto(photoFile, dialog, btnTranscribe)
        );

        scrollView.addView(content);
        dialog.setContentView(scrollView);

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawableResource(
                    android.R.color.black
            );

            window.setLayout(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
        }

        imageView.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    // =====================================
    // NUEVO: TRANSCRIBIR TEXTO CON ML KIT
    // =====================================

    // =====================================
// TRANSCRIBIR TEXTO CON IMAGEN MEJORADA
// =====================================

    private void transcribePhoto(
            File photoFile,
            Dialog photoDialog,
            Button btnTranscribe
    ) {

        if (photoFile == null || !photoFile.exists()) {

            Toast.makeText(
                    this,
                    "No se encontró la fotografía.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        btnTranscribe.setEnabled(false);
        btnTranscribe.setText("Mejorando imagen...");

        Bitmap processedBitmap = null;

        try {

            // Preparar la fotografía antes del reconocimiento.
            processedBitmap = prepareImageForOCR(
                    photoFile.getAbsolutePath()
            );

            if (processedBitmap == null) {

                btnTranscribe.setEnabled(true);
                btnTranscribe.setText("📝 Transcribir texto");

                Toast.makeText(
                        this,
                        "No se pudo mejorar la fotografía.",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            btnTranscribe.setText("Transcribiendo...");

            // ML Kit recibe la imagen ya procesada.
            final Bitmap imageBitmap = processedBitmap;

            InputImage image = InputImage.fromBitmap(
                    imageBitmap,
                    0
            );

            TextRecognizer recognizer = TextRecognition.getClient(
                    TextRecognizerOptions.DEFAULT_OPTIONS
            );

            recognizer.process(image)

                    .addOnSuccessListener(result -> {

                        String recognizedText = result.getText().trim();

                        if (recognizedText.isEmpty()) {

                            Toast.makeText(
                                    this,
                                    "No se encontró texto en la fotografía.",
                                    Toast.LENGTH_LONG
                            ).show();

                        } else {

                            showTranscriptionDialog(
                                    photoFile,
                                    photoDialog,
                                    recognizedText
                            );
                        }
                    })

                    .addOnFailureListener(e -> {

                        Toast.makeText(
                                this,
                                "Error al transcribir: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    })

                    .addOnCompleteListener(task -> {

                        recognizer.close();

                        if (!imageBitmap.isRecycled()) {
                            imageBitmap.recycle();
                        }

                        btnTranscribe.setEnabled(true);
                        btnTranscribe.setText("📝 Transcribir texto");
                    });

        } catch (Exception e) {

            if (processedBitmap != null
                    && !processedBitmap.isRecycled()) {

                processedBitmap.recycle();
            }

            btnTranscribe.setEnabled(true);
            btnTranscribe.setText("📝 Transcribir texto");

            Toast.makeText(
                    this,
                    "No se pudo procesar la fotografía: "
                            + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

// =====================================
// MEJORAR IMAGEN ANTES DEL OCR
// =====================================

    private Bitmap prepareImageForOCR(String imagePath) {

        Bitmap original = decodeOrientedBitmap(
                imagePath,
                1400,
                1800
        );

        if (original == null) {
            return null;
        }

        try {

            // Evitar procesar imágenes demasiado grandes.
            int maxDimension = 1800;

            int width = original.getWidth();
            int height = original.getHeight();

            if (width > maxDimension || height > maxDimension) {

                float scale = Math.min(
                        (float) maxDimension / width,
                        (float) maxDimension / height
                );

                int newWidth = Math.round(width * scale);
                int newHeight = Math.round(height * scale);

                Bitmap resized = Bitmap.createScaledBitmap(
                        original,
                        newWidth,
                        newHeight,
                        true
                );

                original.recycle();
                original = resized;
            }

            // Crear una imagen en escala de grises.
            Bitmap enhanced = Bitmap.createBitmap(
                    original.getWidth(),
                    original.getHeight(),
                    Bitmap.Config.ARGB_8888
            );

            Canvas canvas = new Canvas(enhanced);

            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG |
                            Paint.FILTER_BITMAP_FLAG
            );

            ColorMatrix grayscale = new ColorMatrix();
            grayscale.setSaturation(0);

            // Aumentar contraste y brillo.
            ColorMatrix contrast = new ColorMatrix(
                    new float[]{
                            1.35f, 0, 0, 0, 18,
                            0, 1.35f, 0, 0, 18,
                            0, 0, 1.35f, 0, 18,
                            0, 0, 0, 1, 0
                    }
            );

            grayscale.postConcat(contrast);

            paint.setColorFilter(
                    new ColorMatrixColorFilter(grayscale)
            );

            canvas.drawBitmap(
                    original,
                    0,
                    0,
                    paint
            );

            original.recycle();

            // =================================
            // AUMENTAR NITIDEZ DE LOS TRAZOS
            // =================================

            int imageWidth = enhanced.getWidth();
            int imageHeight = enhanced.getHeight();

            int[] pixels = new int[imageWidth * imageHeight];

            enhanced.getPixels(
                    pixels,
                    0,
                    imageWidth,
                    0,
                    0,
                    imageWidth,
                    imageHeight
            );

            int[] sharpenedPixels = pixels.clone();

            for (int y = 1; y < imageHeight - 1; y++) {

                for (int x = 1; x < imageWidth - 1; x++) {

                    int index = y * imageWidth + x;

                    int center = pixels[index];

                    int left = pixels[index - 1];
                    int right = pixels[index + 1];
                    int top = pixels[index - imageWidth];
                    int bottom = pixels[index + imageWidth];

                    int red = sharpenChannel(
                            Color.red(center),
                            Color.red(left),
                            Color.red(right),
                            Color.red(top),
                            Color.red(bottom)
                    );

                    int green = sharpenChannel(
                            Color.green(center),
                            Color.green(left),
                            Color.green(right),
                            Color.green(top),
                            Color.green(bottom)
                    );

                    int blue = sharpenChannel(
                            Color.blue(center),
                            Color.blue(left),
                            Color.blue(right),
                            Color.blue(top),
                            Color.blue(bottom)
                    );

                    sharpenedPixels[index] = Color.rgb(
                            red,
                            green,
                            blue
                    );
                }
            }

            enhanced.setPixels(
                    sharpenedPixels,
                    0,
                    imageWidth,
                    0,
                    0,
                    imageWidth,
                    imageHeight
            );

            return enhanced;

        } catch (Exception e) {

            if (!original.isRecycled()) {
                original.recycle();
            }

            e.printStackTrace();
            return null;
        }
    }

// =====================================
// AJUSTAR NITIDEZ DE UN CANAL DE COLOR
// =====================================

    private int sharpenChannel(
            int center,
            int left,
            int right,
            int top,
            int bottom
    ) {

        int average = (
                left + right + top + bottom
        ) / 4;

        int result = (int) (
                center + (center - average) * 0.5f
        );

        return Math.max(
                0,
                Math.min(255, result)
        );
    }

    // =====================================
    // MOSTRAR TRANSCRIPCIÓN Y CORRECCIONES
    // =====================================

    // =====================================
// MOSTRAR Y EDITAR TRANSCRIPCIÓN
// =====================================

    private void showTranscriptionDialog(
            File photoFile,
            Dialog photoDialog,
            String recognizedText
    ) {

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                dp(20), dp(8), dp(20), dp(8)
        );

        android.widget.ScrollView scrollView =
                new android.widget.ScrollView(this);

        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);

        // ADVERTENCIA
        TextView information = new TextView(this);

        information.setText(
                "⚠️ La transcripción automática puede contener errores. "
                        + "Revisa el texto y corrige lo necesario antes de guardarlo."
        );

        information.setTextColor(Color.LTGRAY);
        information.setTextSize(14);
        information.setPadding(0, dp(5), 0, dp(12));

        fields.addView(information);

        // TEXTO ORIGINAL
        TextView originalTitle = new TextView(this);

        originalTitle.setText("Texto detectado originalmente");
        originalTitle.setTextColor(Color.rgb(190, 150, 255));
        originalTitle.setTextSize(15);
        originalTitle.setPadding(0, dp(5), 0, dp(5));

        fields.addView(originalTitle);

        TextView originalContent = new TextView(this);

        originalContent.setText(recognizedText);
        originalContent.setTextColor(Color.LTGRAY);
        originalContent.setTextSize(14);
        originalContent.setPadding(
                dp(10), dp(8), dp(10), dp(8)
        );

        originalContent.setBackgroundColor(
                Color.rgb(45, 45, 45)
        );

        fields.addView(originalContent);

        // TEXTO EDITABLE
        TextView editableTitle = new TextView(this);

        editableTitle.setText(
                "Texto para guardar (puedes editarlo)"
        );

        editableTitle.setTextColor(Color.rgb(190, 150, 255));
        editableTitle.setTextSize(15);
        editableTitle.setPadding(
                0, dp(15), 0, dp(5)
        );

        fields.addView(editableTitle);

        EditText etTranscription = new EditText(this);

        // Conservamos el texto original sin modificaciones automáticas.
        etTranscription.setText(recognizedText);

        etTranscription.setTextColor(Color.WHITE);
        etTranscription.setHintTextColor(Color.GRAY);
        etTranscription.setTextSize(15);
        etTranscription.setGravity(Gravity.TOP);
        etTranscription.setMinLines(6);
        etTranscription.setMaxLines(20);
        etTranscription.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        etTranscription.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(160, 110, 220)
                )
        );

        fields.addView(etTranscription);

        scrollView.addView(fields);
        content.addView(scrollView);

        AlertDialog transcriptionDialog =
                new AlertDialog.Builder(this)
                        .setTitle("Revisión de transcripción")
                        .setView(content)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Guardar como nota", null)
                        .create();

        transcriptionDialog.setOnShowListener(d -> {

            transcriptionDialog
                    .getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String transcription = etTranscription
                                .getText()
                                .toString()
                                .trim();

                        if (transcription.isEmpty()) {

                            Toast.makeText(
                                    this,
                                    "La transcripción está vacía.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        if (savePhotoNote(photoFile, transcription)) {

                            Toast.makeText(
                                    this,
                                    "¡Transcripción guardada correctamente!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            transcriptionDialog.dismiss();
                            photoDialog.dismiss();

                            loadMaterials();
                            showFullPhoto(photoFile);
                        }
                    });
        });

        transcriptionDialog.show();
    }
    // =====================================
    // EDITAR O AGREGAR NOTA
    // =====================================

    private void showEditNoteDialog(
            File photoFile,
            Dialog photoDialog
    ) {

        if (!photoFile.exists()) {
            return;
        }

        String currentNote = readPhotoNote(photoFile);

        EditText etNote = new EditText(this);

        etNote.setText(currentNote);
        etNote.setHint("Escribe algo que quieras recordar...");
        etNote.setTextColor(Color.WHITE);
        etNote.setHintTextColor(Color.GRAY);
        etNote.setTextSize(15);
        etNote.setGravity(Gravity.TOP);
        etNote.setMinLines(3);
        etNote.setMaxLines(8);
        etNote.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        etNote.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(160, 110, 220)
                )
        );

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                dp(20), dp(8), dp(20), dp(8)
        );

        content.addView(etNote);

        String title = currentNote.isEmpty()
                ? "Agregar nota"
                : "Editar nota";

        AlertDialog editDialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(content)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar cambios", null)
                .create();

        editDialog.setOnShowListener(d -> {

            editDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String updatedNote = etNote.getText()
                                .toString()
                                .trim();

                        if (savePhotoNote(photoFile, updatedNote)) {

                            Toast.makeText(
                                    this,
                                    "Nota actualizada correctamente.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            editDialog.dismiss();
                            photoDialog.dismiss();

                            loadMaterials();
                            showFullPhoto(photoFile);
                        }
                    });
        });

        editDialog.show();
    }

    // =====================================
    // CONFIRMAR ELIMINACIÓN
    // =====================================

    private void confirmDeletePhoto(File photoFile) {

        new AlertDialog.Builder(this)
                .setTitle("Eliminar fotografía")
                .setMessage(
                        "¿Estás seguro de que deseas eliminar esta fotografía?\n\n"
                                + "Esta acción no se puede deshacer."
                )
                .setNegativeButton("Cancelar", (dialog, which) ->
                        dialog.dismiss()
                )
                .setPositiveButton("Eliminar", (dialog, which) -> {

                    boolean photoDeleted =
                            photoFile.exists() && photoFile.delete();

                    File noteFile = getNoteFile(photoFile);
                    File favoriteFile = getFavoriteFile(photoFile);

                    if (noteFile.exists()) {
                        noteFile.delete();
                    }

                    if (favoriteFile.exists()) {
                        favoriteFile.delete();
                    }

                    if (photoDeleted) {

                        Toast.makeText(
                                this,
                                "Fotografía eliminada correctamente.",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadMaterials();

                    } else {

                        Toast.makeText(
                                this,
                                "No se pudo eliminar la fotografía.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .show();
    }

    // =====================================
    // CALCULAR TAMAÑO DE IMAGEN
    // =====================================

    private int calculateSampleSize(
            BitmapFactory.Options options,
            int requestedWidth,
            int requestedHeight
    ) {

        int height = options.outHeight;
        int width = options.outWidth;

        int sampleSize = 1;

        while (height / sampleSize > requestedHeight * 2
                || width / sampleSize > requestedWidth * 2) {

            sampleSize *= 2;
        }

        return sampleSize;
    }

    // =====================================
    // CONVERTIR DP
    // =====================================

    private int dp(int value) {

        return (int) (
                value * getResources().getDisplayMetrics().density
        );
    }
}