package com.sharad.healthapp;

import com.google.gson.annotations.SerializedName;

public class PredictResponse {

    // Matches "exercise_id" from Flask
    @SerializedName("exercise_id")
    private int exerciseId;

    // Matches "correct_posture" from Flask
    @SerializedName("correct_posture")
    private boolean correctPosture;

    // Matches "reps" from Flask
    @SerializedName("reps")
    private float reps;

    // Getters
    public int getExerciseId() {
        return exerciseId;
    }

    public boolean isCorrectPosture() {
        return correctPosture;
    }

    public float getReps() {
        return reps;
    }

    // Constructor/Setters are optional if using default Gson parsing
    // but they can be added for completeness if desired.
}