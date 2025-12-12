package com.sharad.healthapp;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.pm.PackageManager;
import android.graphics.PointF;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseDetection;
import com.google.mlkit.vision.pose.PoseDetector;
import com.google.mlkit.vision.pose.PoseDetectorOptionsBase;
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions;
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CameraActivity extends AppCompatActivity {

    private static final String TAG = "HealthApp_Camera";
    private static final int REQUEST_CODE_PERMISSIONS = 10;
    private static final String[] REQUIRED_PERMISSIONS = new String[]{"android.permission.CAMERA"};

    // --- Model Configuration ---
    // Match the TIMESTEPS from your Python backend (N=100)
    private static final int MAX_FRAMES_PER_SEQUENCE = 100;

    // UI elements
    private PreviewView viewFinder;
    private TextView textStatus, textCorrectness, textReps;

    // ML Kit and Camera
    private ExecutorService cameraExecutor;
    private PoseDetector poseDetector;
    private TextToSpeech tts;

    // Data Buffer and Control
    private final List<List<Float>> sequenceBuffer = Collections.synchronizedList(new ArrayList<>());
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);
    private DbHelper dbHelper;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);
        dbHelper = new DbHelper(this);
        viewFinder = findViewById(R.id.viewFinder);
        textStatus = findViewById(R.id.text_status);
        textCorrectness = findViewById(R.id.text_correctness);
        textReps = findViewById(R.id.text_reps);

        cameraExecutor = Executors.newSingleThreadExecutor();

        setupPoseDetector();

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS);
        }

        // --- THE FIX: TAP TO START ---
        textStatus.setText("Tap screen to start recording");

        viewFinder.setOnClickListener(v -> {
            if (!isProcessing.get()) {
                synchronized (sequenceBuffer) {
                    sequenceBuffer.clear();
                }
                isProcessing.set(true); // Turn the switch ON
                textStatus.setText("Status: Starting...");
                textCorrectness.setText("Form: ...");
                textReps.setText("Reps: ...");
                Toast.makeText(this, "Recording Started!", Toast.LENGTH_SHORT).show();
            }
        });

        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.ERROR) {
                tts.setLanguage(Locale.US);
            }
        });
    }

    // --- 1. PERMISSIONS AND CAMERA SETUP ---

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    private void setupPoseDetector() {
        // Use the Accurate model for better precision in rehab exercises
        AccuratePoseDetectorOptions options = new AccuratePoseDetectorOptions.Builder()
                .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
                .build();
        poseDetector = PoseDetection.getClient(options);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error binding camera use cases", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        // Select back camera (or front if needed for self-view)
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT) // Use front camera for user self-view
                .build();

        // Preview Use Case
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

        // Image Analysis Use Case (Where ML Kit runs)
        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)// Process the latest frame available
                .build();

        // The core analysis logic
        imageAnalysis.setAnalyzer(cameraExecutor, this::processImageProxy);

        // Bind all use cases
        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
    }

    // --- 2. IMAGE ANALYSIS & POSE DETECTION LOOP ---

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void processImageProxy(ImageProxy imageProxy) {
        if (imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        // Convert the ImageProxy to ML Kit's InputImage format
        InputImage inputImage = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );

        // Run Pose Detection
        poseDetector.process(inputImage)
                .addOnSuccessListener(pose -> {
                    if (isProcessing.get()) {
                        // Pass the detected pose to the buffer manager
                        manageSequenceBuffer(pose);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Pose Detection failed: " + e.getMessage());
                })
                .addOnCompleteListener(task -> {
                    // VERY IMPORTANT: Close the image proxy to release the buffer
                    imageProxy.close();
                });
    }

    // --- 3. DATA BUFFERING AND PREDICTION ---

    private void manageSequenceBuffer(Pose pose) {
        if (pose == null || pose.getAllPoseLandmarks().isEmpty()) {
            return; // Skip frames where pose is not found
        }

        // Use the PoseMapper to convert ML Kit Pose to the 52-float list
        float[] frameFeatures = PoseMapper.exportFrame(pose);
        List<Float> featureList = new ArrayList<>();
        for (float f : frameFeatures) {
            featureList.add(f);
        }

        // Add the frame to the buffer
        synchronized (sequenceBuffer) {
            sequenceBuffer.add(featureList);
            textStatus.setText("Status: Recording frame " + sequenceBuffer.size() + " of " + MAX_FRAMES_PER_SEQUENCE);

            // Check if the buffer is full
            if (sequenceBuffer.size() >= MAX_FRAMES_PER_SEQUENCE) {
                // Stop recording and trigger prediction
                isProcessing.set(false);
                textStatus.setText("Status: Buffer full. Sending for prediction...");
                triggerPrediction();
            }
        }
    }

    // --- 4. NETWORKING: Trigger Prediction ---

    private void triggerPrediction() {
        // Ensure this method is run only once per sequence
        if (isProcessing.compareAndSet(false, true)) { // Use isProcessing to lock the prediction

            // 1. Prepare the JSON body
            Map<String, Object> requestBody = new HashMap<>();

            // The sequence is the entire buffered list of 52-float frames
            // Retrofit/Gson will serialize the List<List<Float>> into the JSON array expected
            requestBody.put("sequence", sequenceBuffer);

            // 2. Call the API
            ApiService apiService = ApiClient.getClient().create(ApiService.class);
            Call<PredictResponse> call = apiService.predict(requestBody);

            call.enqueue(new Callback<PredictResponse>() {
                @Override
                public void onResponse(Call<PredictResponse> call, Response<PredictResponse> response) {
                    // Clear the buffer for the next recording immediately
                    synchronized (sequenceBuffer) {
                        sequenceBuffer.clear();
                    }
                    isProcessing.set(false); // Unlock the buffer for next time

                    if (response.isSuccessful() && response.body() != null) {
                        updateUI(response.body());
                    } else {
                        textStatus.setText("Status: Prediction failed. Response code: " + response.code());
                    }
                }

                @Override
                public void onFailure(Call<PredictResponse> call, Throwable t) {
                    synchronized (sequenceBuffer) {
                        sequenceBuffer.clear();
                    }
                    isProcessing.set(false);
                    textStatus.setText("Status: Network error.");
                    Log.e(TAG, "API call failed", t);
                }
            });
        }
    }

    // --- 5. UI UPDATE AND CLEANUP ---

    // Inside CameraActivity.java

    private void updateUI(PredictResponse result) {
        String correctness = result.isCorrectPosture() ? "CORRECT 👍" : "INCORRECT 👎";
// Instead of just showing text
        String speech = result.isCorrectPosture() ? "Great job!" : "Incorrect form, try again.";
        tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, null);
        // 1. MAP ID TO NAME
        String exerciseName = "Unknown";
        switch (result.getExerciseId()) {
            case 0: exerciseName = "Right Arm Raise"; break;
            case 1: exerciseName = "Arm V-W"; break;
            case 2: exerciseName = "Table Push-up"; break;
            case 3: exerciseName = "Leg Kick (Side)"; break;
            case 4: exerciseName = "Lunge"; break;
            case 5: exerciseName = "Squat"; break;
        }

        textStatus.setText("Analysis Complete!");

        // 2. SHOW NAME INSTEAD OF ID
        textCorrectness.setText("Detected: " + exerciseName + "\nForm: " + correctness);
        String targetName = getIntent().getStringExtra("TARGET_EXERCISE_NAME");
        textReps.setText("Speed/Reps: " + result.getReps());
        if (targetName.equals(exerciseName)) {
            // Check 2: Was the form correct?
            if (result.isCorrectPosture()) {
                // *** THE RECORDING LOGIC ***
                String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                dbHelper.insertRecord(exerciseName, todayDate);
                Log.d(TAG, "Record saved for " + exerciseName + " on " + todayDate);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        poseDetector.close();
    }
}