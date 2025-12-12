import numpy as np
import tensorflow as tf
from tensorflow.keras import layers, models, optimizers, losses, metrics

# ---------------------------------------------------------------------
# LOAD DATA
# ---------------------------------------------------------------------

DATA_PATH = "training/processed.npz"
print("Loading data:", DATA_PATH)

data = np.load(DATA_PATH, allow_pickle=True)

X = data["X"]               # shape: (N, T, F)
y_ex = data["y_ex"]         # categorical exercise labels
y_corr = data["y_corr"]     # 0/1 correctness
y_len = data["y_len"]       # integer rep counts

print("Shapes:")
print("X:", X.shape)
print("y_ex:", y_ex.shape)
print("y_corr:", y_corr.shape)
print("y_len:", y_len.shape)

num_ex_classes = len(np.unique(y_ex))
print("Exercise classes:", num_ex_classes)


# ---------------------------------------------------------------------
# TRAIN / VAL SPLIT
# ---------------------------------------------------------------------

from sklearn.model_selection import train_test_split

X_train, X_val, y_ex_train, y_ex_val, y_corr_train, y_corr_val, y_len_train, y_len_val = \
    train_test_split(X, y_ex, y_corr, y_len, test_size=0.2, random_state=42)

# ---------------------------------------------------------------------
# BUILD MULTI-TASK LSTM MODEL
# ---------------------------------------------------------------------

timesteps = X.shape[1]
features = X.shape[2]

inputs = layers.Input(shape=(timesteps, features))

# Shared LSTM backbone
x = layers.Masking(mask_value=0.0)(inputs)
x = layers.LSTM(128, return_sequences=False)(x)
x = layers.Dropout(0.3)(x)
x = layers.Dense(64, activation="relu")(x)

# OUTPUT 1 — Exercise Classification
out_ex = layers.Dense(num_ex_classes, activation="softmax", name="exercise_output")(x)

# OUTPUT 2 — Posture Correctness (binary)
out_corr = layers.Dense(1, activation="sigmoid", name="correctness_output")(x)

# OUTPUT 3 — Rep Count (regression)
out_len = layers.Dense(1, activation="linear", name="length_output")(x)

model = models.Model(inputs=inputs, outputs=[out_ex, out_corr, out_len])

model.compile(
    optimizer=optimizers.Adam(1e-3),
    loss={
        "exercise_output": losses.SparseCategoricalCrossentropy(),
        "correctness_output": losses.BinaryCrossentropy(),
        "length_output": losses.MeanSquaredError(),
    },
    metrics={
        "exercise_output": ["accuracy"],
        "correctness_output": ["accuracy"],
        "length_output": ["mse"],
    },
    loss_weights={
        "exercise_output": 1.0,
        "correctness_output": 0.5,
        "length_output": 0.2,
    }
)

model.summary()

# ---------------------------------------------------------------------
# TRAIN
# ---------------------------------------------------------------------

callbacks = [
    tf.keras.callbacks.ModelCheckpoint(
        "training/model_best.keras",
        save_best_only=True,
        monitor="val_loss",
        mode="min"
    ),
    tf.keras.callbacks.EarlyStopping(
        monitor="val_loss",
        patience=10,
        restore_best_weights=True
    )
]

history = model.fit(
    X_train,
    {
        "exercise_output": y_ex_train,
        "correctness_output": y_corr_train,
        "length_output": y_len_train
    },
    validation_data=(
        X_val,
        {
            "exercise_output": y_ex_val,
            "correctness_output": y_corr_val,
            "length_output": y_len_val
        }
    ),
    epochs=50,
    batch_size=32,
    callbacks=callbacks
)

# ---------------------------------------------------------------------
# SAVE FINAL MODEL
# ---------------------------------------------------------------------

model.save("training/model_final.keras")
print("Model saved!")
