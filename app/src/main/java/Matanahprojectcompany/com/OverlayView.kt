package matanahcompany.com

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import org.opencv.core.Point

/**
 * OverlayView that supports:
 *  - drawing rectangles from FaceAnalyzer via setFaces(List<Rect>)
 *  - drawing a face bitmap via setFaceBitmap(Bitmap)
 *  - optional landmarks warping via setFaceLandmarks(List<Point>)
 */
class OverlayView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var faces: List<Rect> = emptyList()
    private var faceBitmap: Bitmap? = null
    private var faceRect: Rect? = null
    private var faceLandmarks: List<Point>? = null

    private val paint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    // Called by FaceAnalyzer: draw rectangles for detected faces
    fun setFaces(faceRects: List<Rect>) {
        faces = faceRects
        // Clear any single-face bitmap when drawing rectangles
        faceBitmap = null
        faceRect = null
        invalidate()
    }

    // Optional: set a single face bitmap and where to draw it
    fun setFaceBitmap(bitmap: Bitmap?, destRect: Rect?) {
        faceBitmap = bitmap
        faceRect = destRect
        // Clear rectangle list when showing a bitmap
        faces = emptyList()
        invalidate()
    }

    // Optional: set landmarks for warping the faceBitmap
    fun setFaceLandmarks(points: List<Point>?) {
        faceLandmarks = points
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw rectangles for multi-face detection
        if (faces.isNotEmpty()) {
            for (rect in faces) {
                canvas.drawRect(rect, paint)
            }
            return
        }

        // If a single face bitmap is provided, draw it (warped if landmarks available)
        faceBitmap?.let { bmp ->
            faceRect?.let { rect ->
                val landmarks = faceLandmarks
                if (landmarks != null && landmarks.size >= 68) {
                    val warped = warpBitmapToLandmarks(bmp, landmarks)
                    canvas.drawBitmap(warped, rect.left.toFloat(), rect.top.toFloat(), null)
                } else {
                    val scaled = Bitmap.createScaledBitmap(bmp, rect.width(), rect.height(), true)
                    canvas.drawBitmap(scaled, rect.left.toFloat(), rect.top.toFloat(), null)
                }
            } ?: run {
                // If no destination rect, draw bitmap at (0,0)
                canvas.drawBitmap(bmp, 0f, 0f, null)
            }
        }
    }

    // Warp function using 3 landmark anchors (left eye, right eye, mouth)
    private fun warpBitmapToLandmarks(src: Bitmap, landmarks: List<Point>): Bitmap {
        val srcPoints = floatArrayOf(
            src.width * 0.3f, src.height * 0.4f,
            src.width * 0.7f, src.height * 0.4f,
            src.width * 0.5f, src.height * 0.7f
        )

        val dstPoints = floatArrayOf(
            landmarks[36].x.toFloat(), landmarks[36].y.toFloat(),
            landmarks[45].x.toFloat(), landmarks[45].y.toFloat(),
            landmarks[48].x.toFloat(), landmarks[48].y.toFloat()
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 3)
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }
}