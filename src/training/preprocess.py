# src/training/preprocess.py
import os
import glob
import numpy as np
import pandas as pd
from tqdm import tqdm

# CONFIG
DATA_ROOT = os.path.join("", "data")
JOINTS_DIR = os.path.join(DATA_ROOT, "2d_joints")   # folder containing ex1, ex2, ...
SEG_CSV = os.path.join(DATA_ROOT, "segmentation.csv")
OUTPUT_PATH = os.path.join( "training", "processed.npz")

# Hyperparams
SEQ_LEN = 100      # frames per sample (pad/truncate)
USE_CAMERA = "c17" # pick camera view substring used in .npy filenames (c17 or c18)

# helper: find joint file path for a given video_id
def find_joint_file(video_id):
    # search through subfolders (ex1, ex2, ...)
    pattern = os.path.join(JOINTS_DIR, "**", f"{video_id}*{USE_CAMERA}*.npy")
    results = glob.glob(pattern, recursive=True)
    if not results:
        # sometimes filenames use uppercase/lowercase variants; try a more permissive pattern
        pattern2 = os.path.join(JOINTS_DIR, "**", f"{video_id}*{USE_CAMERA}*")
        results = glob.glob(pattern2, recursive=True)
        # filter for npy
        results = [r for r in results if r.lower().endswith(".npy")]
    return results[0] if results else None

# normalize sequence: subtract hips (joint 0), scale by shoulder distance if available
def normalize_seq(seq2d):
    # seq2d shape: (frames, n_joints, 2)
    # use hips index 0 as center
    center = seq2d[:, 0:1, :]  # shape (frames,1,2)
    seq = seq2d - center       # center on hips

    # compute shoulder distance (left shoulder idx 6, right shoulder idx 11) if available
    try:
        left = seq2d[:, 6, :]
        right = seq2d[:, 11, :]
        shoulder_dist = np.linalg.norm(left - right, axis=1).mean()
        if shoulder_dist <= 1e-6:
            shoulder_dist = np.linalg.norm(seq).max()
    except Exception:
        shoulder_dist = np.linalg.norm(seq).max()

    if shoulder_dist <= 1e-6:
        shoulder_dist = 1.0

    seq = seq / shoulder_dist
    return seq

def seq_to_features(seq2d, seq_len=SEQ_LEN):
    # seq2d: (frames, n_joints, 2) -> flatten to (frames, n_joints*2)
    f = seq2d.reshape(seq2d.shape[0], -1)
    if f.shape[0] < seq_len:
        pad = np.zeros((seq_len - f.shape[0], f.shape[1]), dtype=f.dtype)
        f = np.vstack([f, pad])
    else:
        f = f[:seq_len, :]
    return f  # shape (seq_len, n_joints*2)

def main():
    print("Loading segmentation CSV...")
    # Segmentation.csv uses semicolons; read accordingly
    df = pd.read_csv(SEG_CSV, sep=";")
    print("Columns:", df.columns.tolist())

    X_list, y_ex_list, y_corr_list, y_len_list = [], [], [], []

    missing = 0
    for idx, row in tqdm(df.iterrows(), total=len(df)):
        video_id = str(row["video_id"]).strip()
        start = int(row["first_frame"])
        end = int(row["last_frame"])
        exercise_id = int(row["exercise_id"])  # 1..6
        correctness = int(row["correctness"])  # 1 = correct, 0 = incorrect
        # repetition length in frames
        rep_len = end - start + 1

        joint_file = find_joint_file(video_id)
        if joint_file is None:
            missing += 1
            # skip if not found
            # print(f"Missing joint file for {video_id}")
            continue

        data = np.load(joint_file)  # expected shape (frames, n_joints, 2)
        # Some files might have shape (n_joints, 2, frames) or other; try to normalize
        if data.ndim == 3 and data.shape[2] == 2 and data.shape[1] == 26:
            # shape (frames, 26, 2) expected
            seq2d = data
        elif data.ndim == 3 and data.shape[1] == 26 and data.shape[2] >= 2:
            # fallback: (frames, 26, 2)
            seq2d = data[:, :26, :2]
        else:
            # attempt transpose heuristics
            if data.ndim == 3 and data.shape[0] == 26:
                # maybe (26, frames, 2) -> (frames,26,2)
                if data.shape[2] == 2:
                    seq2d = np.transpose(data, (1, 0, 2))
                else:
                    seq2d = data.transpose(1, 0, 2)[:, :26, :2]
            else:
                print(f"Unrecognized shape {data.shape} in {joint_file}; skipping")
                continue

        # bounds safety
        if end > seq2d.shape[0] - 1:
            # clamp end
            end = seq2d.shape[0] - 1
            if start > end:
                continue

        rep_seq = seq2d[start:end + 1]  # inclusive end
        # normalize
        rep_seq = normalize_seq(rep_seq)
        feat = seq_to_features(rep_seq)

        X_list.append(feat)
        y_ex_list.append(exercise_id - 1)   # 0-based
        y_corr_list.append(correctness)
        y_len_list.append(rep_len)

    print(f"Missing joint files for {missing} entries.")
    X = np.stack(X_list)     # (N, SEQ_LEN, feat)
    y_ex = np.array(y_ex_list, dtype=np.int32)
    y_corr = np.array(y_corr_list, dtype=np.int32)
    y_len = np.array(y_len_list, dtype=np.float32)

    print("Shapes:", X.shape, y_ex.shape, y_corr.shape, y_len.shape)
    print("Saving to", OUTPUT_PATH)
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    np.savez_compressed(OUTPUT_PATH, X=X, y_ex=y_ex, y_corr=y_corr, y_len=y_len)
    print("Done.")

if __name__ == "__main__":
    main()
