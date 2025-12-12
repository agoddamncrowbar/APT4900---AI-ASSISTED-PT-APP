package com.sharad.healthapp;

import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

// NOTE: Ensure your dependencies are set to ML Kit, not MediaPipe Tasks.

public class PoseMapper {

    // ---------------------------------------------------------
    // CONFIGURATION
    // ---------------------------------------------------------
    // Multiplier to match training data magnitude (adjust this if needed)
    private static final float SCALE_FACTOR = 3.5f;

    public static float[] exportFrame(Pose pose) {
        float[] frameFeatures = new float[52];

        // --- 1. EXTRACT KEY POINTS (Synthesis and Averaging) ---

        // Use default getPoint, which returns (0,0) if landmark is null
        PointF leftHip = getPoint(pose, PoseLandmark.LEFT_HIP);
        PointF rightHip = getPoint(pose, PoseLandmark.RIGHT_HIP);
        PointF leftShoulder = getPoint(pose, PoseLandmark.LEFT_SHOULDER);
        PointF rightShoulder = getPoint(pose, PoseLandmark.RIGHT_SHOULDER);

        // Calculate Centers/Approximations
        PointF hipsCenter = midPoint(leftHip, rightHip);
        PointF neckCenter = midPoint(leftShoulder, rightShoulder);
        PointF spineApprox = midPoint(hipsCenter, neckCenter);

        // --- 2. DEFINE THE MAPPING (Mapping 26 joints to 52 floats) ---

        PointF[] joints = new PointF[26];

        joints[0] = hipsCenter;
        joints[1] = spineApprox;
        joints[2] = spineApprox;
        joints[3] = neckCenter;
        joints[4] = getPoint(pose, PoseLandmark.NOSE);
        joints[5] = getPoint(pose, PoseLandmark.NOSE);

        joints[6] = leftShoulder;
        joints[7] = getPoint(pose, PoseLandmark.LEFT_ELBOW);
        joints[8] = getPoint(pose, PoseLandmark.LEFT_WRIST);
        joints[9] = getPoint(pose, PoseLandmark.LEFT_WRIST);
        joints[10] = getPoint(pose, PoseLandmark.LEFT_INDEX);

        joints[11] = rightShoulder;
        joints[12] = getPoint(pose, PoseLandmark.RIGHT_ELBOW);
        joints[13] = getPoint(pose, PoseLandmark.RIGHT_WRIST);
        joints[14] = getPoint(pose, PoseLandmark.RIGHT_WRIST);
        joints[15] = getPoint(pose, PoseLandmark.RIGHT_INDEX);

        joints[16] = leftHip;
        joints[17] = getPoint(pose, PoseLandmark.LEFT_KNEE);
        joints[18] = getPoint(pose, PoseLandmark.LEFT_ANKLE);
        joints[19] = getPoint(pose, PoseLandmark.LEFT_FOOT_INDEX);
        joints[20] = getPoint(pose, PoseLandmark.LEFT_FOOT_INDEX);

        joints[21] = rightHip;
        joints[22] = getPoint(pose, PoseLandmark.RIGHT_KNEE);
        joints[23] = getPoint(pose, PoseLandmark.RIGHT_ANKLE);
        joints[24] = getPoint(pose, PoseLandmark.RIGHT_FOOT_INDEX);
        joints[25] = getPoint(pose, PoseLandmark.RIGHT_FOOT_INDEX);

        // --- 3. NORMALIZE & FLATTEN ---
        int index = 0;
        for (PointF joint : joints) {
            // RELATIVE POSITION: Subtract Hip Center from everything (HipsCenter is joints[0])
            float relX = joint.x - hipsCenter.x;
            float relY = joint.y - hipsCenter.y;

            // SCALING: Match the magnitude of training data
            frameFeatures[index++] = relX * SCALE_FACTOR;
            frameFeatures[index++] = relY * SCALE_FACTOR;
        }

        return frameFeatures;
    }

    // --- Helpers ---

    private static PointF getPoint(Pose pose, int landmarkType) {
        PoseLandmark lm = pose.getPoseLandmark(landmarkType);
        if (lm != null) {
            return new PointF(lm.getPosition().x, lm.getPosition().y);
        }
        return new PointF(0f, 0f);
    }


    private static PointF midPoint(PointF p1, PointF p2) {
        return new PointF((p1.x + p2.x) / 2.0f, (p1.y + p2.y) / 2.0f);
    }

    // Simple PointF class (ML Kit uses Android's PointF, but this is safer)
    public static class PointF {
        float x, y;
        PointF(float x, float y) { this.x = x; this.y = y; }
    }
}