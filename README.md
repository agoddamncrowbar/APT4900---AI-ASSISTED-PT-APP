# **Physical Therapy Exercise Classification System**

*A Machine Learning–Powered Rehabilitation Support Tool Using Pose Estimation*

## **Overview**

This project implements an end-to-end machine learning system for **classifying physical therapy exercises** using pose data. The ML model is trained using the **REHAB24-6 Physical Therapy Dataset** and deployed via a **Flask backend**, which receives pose keypoints from an Android application and returns:

* Predicted exercise type
* Correctness label
* Estimated number of repetitions

The Android client uses **Google’s ML Kit Pose Estimator** and the device camera to collect 2D pose landmarks. These pose points are sent to the Flask API for inference.

This system demonstrates how pose estimation and ML classification can be combined to support automated rehabilitation monitoring.

---

## **Dataset**

Training data was sourced from the publicly available REHAB24-6 dataset on Zenodo:
[https://zenodo.org/records/13305826](https://zenodo.org/records/13305826)

### **Dataset Contents**

The dataset contains **65 motion recordings** (184,825 frames at 30 FPS) with multiple synchronized modalities:

* **RGB videos** (horizontal + vertical camera)
* **3D and 2D motion capture marker positions** (41 markers)
* **3D and 2D skeleton joint positions** (26 joints)
* **Annotated exercise repetitions** (Segmentation.csv) including:

  * Start/end frame segmentation
  * Binary correctness label
  * Exercise direction
  * Lighting condition label

### **Exercises Included**

The dataset supports classification of six rehabilitation exercises:

1. **Ex1 – Arm Abduction**
   Sideways raising of the straightened right arm.
2. **Ex2 – Arm VW**
   Fluent transition between V-shape (arms straight up) and W-shape (elbows down).
3. **Ex3 – Push-ups**
   Push-ups performed with hands on a table.
4. **Ex4 – Leg Abduction**
   Sideways raising of the straightened leg.
5. **Ex5 – Leg Lunge**
   Lowering the back knee while maintaining a right angle on the front knee.
6. **Ex6 – Squats**

These classes were used to train the model responsible for classifying user-performed exercises.

### **Citation (Required)**

If referencing this dataset or project, cite the dataset authors:

> **Černek, A., Sedmidubsky, J., Budikova P. (2024). REHAB24-6: Physical Therapy Dataset for Analyzing Pose Estimation Methods. 17th International Conference on Similarity Search and Applications (SISAP). Springer, 14 pages.**

---

## **System Architecture**

### **1. Android Application**

* Captures video using the device camera
* Extracts pose landmarks using **Google ML Kit Pose Estimator**
* Sends pose data (per frame or per sequence) to the Flask backend
* Displays classification results and repetition counts returned by the server

### **2. Flask Backend**

* Hosts the machine learning model
* Receives pose keypoints from the Android client
* Preprocesses the pose sequence
* Performs inference:

  * Exercise classification
  * Correctness prediction
  * Repetition estimation
* Returns structured JSON results to the app

### **3. Machine Learning Pipeline**

* Data extraction and preprocessing from REHAB24-6
* Normalization of pose coordinates
* Sequence modeling (e.g., LSTM/CNN/Transformer — depending on implementation)
* Multi-label output:

  * **Exercise Type** (Ex1–Ex6)
  * **Correct/Incorrect**
  * **Repetition Counting**

---

## **Features**

✔ Real-time exercise classification
✔ Rep counting based on temporal segmentation
✔ Correctness evaluation trained on expert-annotated dataset
✔ Fully mobile-integrated ML system
✔ Flask API for remote inference

---

## **Installation & Setup**

### **Backend (Flask)**

```bash
pip install -r requirements.txt
python app.py
```

### **Android App**

* Open project in Android Studio
* Configure API endpoint to the Flask server
* Build and run on device

---

## **API Endpoints**

### **POST /predict**

Send pose keypoints:

```json
{
  "pose_sequence": [
    [x1, y1, z1, ...],
    [x2, y2, z2, ...],
    ...
  ]
}
```

**Response:**

```json
{
  "exercise": "Ex3",
  "correctness": "correct",
  "repetitions": 12
}
```

---

## **Results**

The trained model successfully:

* Distinguishes between all six exercises
* Detects correct vs incorrect form based on dataset labels
* Estimates repetition counts from pose sequences

Performance varies by exercise and form complexity but demonstrates practical applicability for physical therapy monitoring.

---

## **Project Structure**

```
/android-app        # Android client application
/backend            # Flask server and ML inference code
/model              # Trained model files
/data               # Scripts for preprocessing dataset
README.md
```

---

## **Future Improvements**

* Add real-time feedback cues
* Train a more robust temporal model (Transformers / TCN)
* Expand dataset using user-captured samples
* Integrate full video streaming for continuous tracking

---

## **License**

This project is for academic use only. Dataset licensing follows the terms provided on the Zenodo record.


