from flask import Flask, request, jsonify
import numpy as np
import tensorflow as tf

app = Flask(__name__)

# Load model at startup
MODEL_PATH = "training/model_final.keras"
print("Loading model:", MODEL_PATH)
model = tf.keras.models.load_model(MODEL_PATH)

TIMESTEPS = 100   # same as used in training
FEATURES = 52    


def pad_sequence(seq, max_len):
    seq = np.array(seq)
    if len(seq) >= max_len:
        return seq[:max_len]
    padding = np.zeros((max_len - len(seq), seq.shape[1]))
    return np.vstack([seq, padding])


@app.route("/predict", methods=["POST"])
def predict():
    data = request.get_json()

    if "sequence" not in data:
        return jsonify({"error": "Missing 'sequence' key"}), 400

    seq = data["sequence"]     # list of frames

    # Pad to TIMESTEPS
    seq = pad_sequence(seq, TIMESTEPS)
    seq = np.expand_dims(seq, axis=0)  # batch dimension

    # Model inference
    ex_pred, corr_pred, len_pred = model.predict(seq)

    exercise_id = int(np.argmax(ex_pred))
    correct = bool(corr_pred[0][0] > 0.5)
    reps = float(len_pred[0][0])

    return jsonify({
        "exercise_id": exercise_id,
        "correct_posture": correct,
        "reps": round(reps, 2)
    })


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=8000)
