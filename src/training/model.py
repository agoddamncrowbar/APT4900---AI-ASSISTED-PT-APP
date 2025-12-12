# src/training/model.py
import tensorflow as tf
from tensorflow.keras import layers, Model, Input

def build_multitask_lstm(seq_len=100, feature_dim=52, num_exercises=6):
    inputs = Input(shape=(seq_len, feature_dim), name="input_seq")
    x = layers.Masking(mask_value=0.0)(inputs)
    x = layers.LSTM(128, return_sequences=True, name="lstm_1")(x)
    x = layers.Dropout(0.3)(x)
    x = layers.LSTM(64, name="lstm_2")(x)
    shared = layers.Dense(64, activation="relu", name="shared_dense")(x)

    ex_out = layers.Dense(num_exercises, activation="softmax", name="exercise_output")(shared)
    corr_out = layers.Dense(1, activation="sigmoid", name="correctness_output")(shared)
    len_out = layers.Dense(1, activation="linear", name="length_output")(shared)

    model = Model(inputs=inputs, outputs=[ex_out, corr_out, len_out])
    model.compile(
        optimizer="adam",
        loss={
            "exercise_output": "sparse_categorical_crossentropy",
            "correctness_output": "binary_crossentropy",
            "length_output": "mse",
        },
        metrics={
            "exercise_output": "accuracy",
            "correctness_output": "accuracy",
            "length_output": "mae",
        },
    )
    return model
