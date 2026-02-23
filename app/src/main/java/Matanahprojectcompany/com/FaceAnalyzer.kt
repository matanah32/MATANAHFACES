package matanahcompany.com

import android.content.Context
import android.graphics.*
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfRect
import org.opencv.core.Rect as CvRect
import org.opencv.objdetect.CascadeClassifier
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

class FaceAnalyzer(private val overlayView: OverlayView) : ImageAnalysis.Analyzer {

    private var classifier: CascadeClassifier? = null

    init {
        try {
            val context: Context = overlayView.context
            val inputStream = context.resources.openRawResource(R.raw.haarcascade_frontalface_default)
            val cascadeDir = context.getDir("cascade", Context.MODE_PRIVATE)
            val cascadeFile = File(cascadeDir, "haarcascade_frontalface_default.xml")

            val outputStream = FileOutputStream(cascadeFile)
            val buffer = ByteArray(4096)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
            }
            inputStream.close()
            outputStream.close()

            classifier = CascadeClassifier(cascadeFile.absolutePath)
            if (classifier == null || classifier!!.empty()) {
                Log.e("FaceAnalyzer", "Failed to load cascade classifier")
                classifier = null
            } else {
                Log.d("FaceAnalyzer", "Cascade classifier loaded")
            }
            cascadeDir.delete()
        } catch (e: Exception) {
            Log.e("FaceAnalyzer", "Error loading cascade", e)
        }
    }

    override fun analyze(image: ImageProxy) {
        if (classifier == null) {
            image.close()
            return
        }

        val bitmap = imageProxyToBitmap(image)
        if (bitmap == null) {
            image.close()
            return
        }

        val mat = Mat()
        Utils.bitmapToMat(bitmap, mat)

        val faces = MatOfRect()
        classifier?.detectMultiScale(mat, faces)

        val faceRects = faces.toArray().map { rect: CvRect ->
            Rect(rect.x, rect.y, rect.width, rect.height)
        }

        overlayView.setFaces(faceRects)
        image.close()
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        return try {
            val nv21 = yuv420ToNv21(image)
            val yuvImage = YuvImage(
                nv21,
                ImageFormat.NV21,
                image.width,
                image.height,
                null
            )
            val out = java.io.ByteArrayOutputStream()
            yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 100, out)
            val jpegBytes = out.toByteArray()
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
        } catch (e: Exception) {
            Log.e("FaceAnalyzer", "Conversion error", e)
            null
        }
    }

    private fun yuv420ToNv21(image: ImageProxy): ByteArray {
        val yBuffer: ByteBuffer = image.planes[0].buffer
        val uBuffer: ByteBuffer = image.planes[1].buffer
        val vBuffer: ByteBuffer = image.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        yBuffer.get(nv21, 0, ySize)

        var pos = ySize
        while (vBuffer.hasRemaining() && uBuffer.hasRemaining()) {
            nv21[pos++] = vBuffer.get()
            nv21[pos++] = uBuffer.get()
        }

        return nv21
    }
}