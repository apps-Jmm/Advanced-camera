package com.apps_jmm.advancedcamera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import java.io.IOException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var imageView: ImageView
    private lateinit var videoView: VideoView
    private lateinit var status: TextView
    private var imageCapture: ImageCapture? = null
    private var cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private var showingMedia = false
    private var externalCaptureAction: String? = null
    private var externalOutputUri: Uri? = null

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) handlePickedMedia(uri, false) else cancelExternalCapture()
    }
    private val videoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) handlePickedMedia(uri, true) else cancelExternalCapture()
    }
    private val permissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else status.text = "Camera permission is required for live preview."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        externalCaptureAction = intent.action?.takeIf {
            it == MediaStore.ACTION_IMAGE_CAPTURE || it == MediaStore.ACTION_VIDEO_CAPTURE
        }
        externalOutputUri = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT)
        }
        when (externalCaptureAction) {
            MediaStore.ACTION_IMAGE_CAPTURE -> {
                status.text = "Choose an image to return to the requesting app"
                imagePicker.launch("image/*")
            }
            MediaStore.ACTION_VIDEO_CAPTURE -> {
                status.text = "Choose a video to return to the requesting app"
                videoPicker.launch("video/*")
            }
            else -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED) startCamera()
                else permissionRequest.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF101114.toInt())
        }
        status = TextView(this).apply {
            text = "ADVANCED CAMERA • LIVE"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(12, 14, 12, 14)
        }
        val stage = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()) }
        previewView = PreviewView(this).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
        imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }
        videoView = VideoView(this).apply { visibility = View.GONE }
        stage.addView(previewView, FrameLayout.LayoutParams(-1, -1))
        stage.addView(imageView, FrameLayout.LayoutParams(-1, -1))
        stage.addView(videoView, FrameLayout.LayoutParams(-1, -1))
        root.addView(status)
        root.addView(stage, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 10, 10, 16)
        }
        val mediaRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        mediaRow.addView(makeButton("Use image") { imagePicker.launch("image/*") })
        mediaRow.addView(makeButton("Use video") { videoPicker.launch("video/*") })
        mediaRow.addView(makeButton("Live camera") { showLiveCamera() })
        mediaRow.addView(makeButton("Browser lab") {
            startActivity(Intent(this, BrowserCameraLabActivity::class.java))
        })
        val cameraRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        cameraRow.addView(makeButton("Switch camera") { switchCamera() })
        cameraRow.addView(makeButton("Take photo") { capturePhoto() })
        controls.addView(mediaRow)
        controls.addView(cameraRow)
        root.addView(controls)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(0, 52, 1f).apply {
                setMargins(3, 3, 3, 3)
            }
        }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                provider.unbindAll()
                provider.bindToLifecycle(this, cameraSelector, preview, imageCapture)
                status.text = "LIVE CAMERA • " + if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) "REAR" else "FRONT"
            } catch (e: Exception) {
                status.text = "Unable to start camera: " + (e.localizedMessage ?: "unknown error")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun capturePhoto() {
        val capture = imageCapture ?: run {
            status.text = "Camera is not ready."
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "ADV_" + System.currentTimeMillis() + ".jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AdvancedCamera")
        }
        val output = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(output, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    status.text = "Photo saved to Pictures/AdvancedCamera"
                }
                override fun onError(exception: ImageCaptureException) {
                    status.text = "Capture failed: " + exception.localizedMessage
                }
            })
    }

    private fun switchCamera() {
        cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA)
            CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        showLiveCamera()
    }

    private fun handlePickedMedia(uri: Uri, isVideo: Boolean) {
        if (externalCaptureAction != null) {
            try {
                val output = externalOutputUri
                if (output != null) {
                    contentResolver.openInputStream(uri).use { input ->
                        if (input == null) throw IOException("Cannot read selected media")
                        contentResolver.openOutputStream(output, "w").use { stream ->
                            if (stream == null) throw IOException("Cannot write requested output")
                            input.copyTo(stream)
                        }
                    }
                    setResult(RESULT_OK, Intent().addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    ))
                } else {
                    val result = Intent().setData(uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    result.clipData = android.content.ClipData.newRawUri("selected-media", uri)
                    setResult(RESULT_OK, result)
                }
                finish()
            } catch (e: Exception) {
                status.text = "Could not return selected media: " + (e.localizedMessage ?: "unknown error")
                setResult(RESULT_CANCELED)
                finish()
            }
            return
        }
        if (isVideo) showVideo(uri) else showImage(uri)
    }

    private fun cancelExternalCapture() {
        if (externalCaptureAction != null) {
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun showImage(uri: Uri) {
        showingMedia = true
        videoView.stopPlayback()
        videoView.visibility = View.GONE
        previewView.visibility = View.GONE
        imageView.setImageURI(uri)
        imageView.visibility = View.VISIBLE
        status.text = "IMAGE SOURCE • displayed inside Advanced Camera only"
    }

    private fun showVideo(uri: Uri) {
        showingMedia = true
        imageView.visibility = View.GONE
        previewView.visibility = View.GONE
        videoView.visibility = View.VISIBLE
        videoView.setVideoURI(uri)
        videoView.setOnPreparedListener { player ->
            player.isLooping = true
            videoView.start()
        }
        status.text = "VIDEO SOURCE • looping inside Advanced Camera only"
    }

    private fun showLiveCamera() {
        showingMedia = false
        imageView.visibility = View.GONE
        videoView.stopPlayback()
        videoView.visibility = View.GONE
        previewView.visibility = View.VISIBLE
        startCamera()
    }

    override fun onStop() {
        super.onStop()
        if (showingMedia) videoView.pause()
    }

    override fun onDestroy() {
        videoView.stopPlayback()
        super.onDestroy()
    }
}
