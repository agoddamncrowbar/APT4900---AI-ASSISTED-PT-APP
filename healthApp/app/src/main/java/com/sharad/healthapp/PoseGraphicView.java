package com.sharad.healthapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

public class PoseGraphicView extends View {
    private Pose currentPose;
    private final Paint pointPaint;
    private final Paint linePaint;

    // Scale factors to map camera coordinates to screen coordinates
    private float scaleX = 1.0f;
    private float scaleY = 1.0f;

    public PoseGraphicView(Context context, AttributeSet attrs) {
        super(context, attrs);

        pointPaint = new Paint();
        pointPaint.setColor(Color.CYAN);
        pointPaint.setStrokeWidth(20f);
        pointPaint.setStyle(Paint.Style.FILL);

        linePaint = new Paint();
        linePaint.setColor(Color.WHITE);
        linePaint.setStrokeWidth(8f);
        linePaint.setStyle(Paint.Style.STROKE);
    }

    public void setPose(Pose pose, int imageWidth, int imageHeight) {
        this.currentPose = pose;
        // Calculate scale based on view size vs image size
        this.scaleX = (float) getWidth() / imageWidth;
        this.scaleY = (float) getHeight() / imageHeight;

        // Force a redraw
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (currentPose == null) return;

        // Draw basic skeleton connections
        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER);
        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_ELBOW);
        drawLine(canvas, PoseLandmark.LEFT_ELBOW, PoseLandmark.LEFT_WRIST);
        drawLine(canvas, PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_ELBOW);
        drawLine(canvas, PoseLandmark.RIGHT_ELBOW, PoseLandmark.RIGHT_WRIST);

        drawLine(canvas, PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP);
        drawLine(canvas, PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP);
        drawLine(canvas, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP);

        drawLine(canvas, PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE);
        drawLine(canvas, PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE);
        drawLine(canvas, PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE);
        drawLine(canvas, PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE);
    }

    private void drawLine(Canvas canvas, int startLandmark, int endLandmark) {
        PoseLandmark start = currentPose.getPoseLandmark(startLandmark);
        PoseLandmark end = currentPose.getPoseLandmark(endLandmark);

        if (start != null && end != null) {
            // NOTE: If using Front Camera, you might need to mirror X:
            // float startX = getWidth() - (start.getPosition().x * scaleX);

            canvas.drawLine(
                    start.getPosition().x * scaleX, start.getPosition().y * scaleY,
                    end.getPosition().x * scaleX, end.getPosition().y * scaleY,
                    linePaint
            );
            // Draw joints
            canvas.drawCircle(start.getPosition().x * scaleX, start.getPosition().y * scaleY, 10f, pointPaint);
        }
    }
}