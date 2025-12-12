package com.sharad.healthapp;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // --- EXERCISE CARD SETUP ---

        // Ex6: Squats
        setupCardClickListener(R.id.card_squat, "Squat");

        // Ex1: Arm Abduction (Right Arm Raise)
        setupCardClickListener(R.id.card_arm_abduction, "Right Arm Raise");

        // Ex2: Arm VW Transition
        setupCardClickListener(R.id.card_arm_vw, "Arm V-W");

        // Ex3: Table Push-ups
        setupCardClickListener(R.id.card_push_up, "Table Push-up");

        // Ex4: Leg Abduction
        setupCardClickListener(R.id.card_leg_abduction, "Leg Kick (Side)");

        // Ex5: Leg Lunge
        setupCardClickListener(R.id.card_leg_lunge, "Lunge");


        // Quick Toast to confirm app loaded
        Toast.makeText(this, "Welcome to Rehab App", Toast.LENGTH_SHORT).show();
    }

    // Helper function to simplify the setup
    private void setupCardClickListener(int cardId, String exerciseName) {
        View cardView = findViewById(cardId);
        if (cardView != null) {
            cardView.setOnClickListener(v -> launchCamera(exerciseName));
        }
    }

    private void launchCamera(String exerciseName) {
        Intent intent = new Intent(this, CameraActivity.class);
        // Pass the target exercise name to the camera
        intent.putExtra("TARGET_EXERCISE_NAME", exerciseName);
        startActivity(intent);
    }
}