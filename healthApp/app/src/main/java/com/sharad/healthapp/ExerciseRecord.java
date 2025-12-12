package com.sharad.healthapp;

public class ExerciseRecord {
    public static final String TABLE_NAME = "exercise_log";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_EXERCISE_NAME = "exercise_name";
    public static final String COLUMN_DATE = "log_date"; // Format: YYYY-MM-DD

    private int id;
    private String exerciseName;
    private String logDate;

    // Constructors (omitted for brevity)
    // Getters and Setters (omitted for brevity)
    // ... make sure to add them
}