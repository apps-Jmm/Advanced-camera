package com.apps_jmm.advancedcamera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class BrowserCameraLabActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private lateinit var status: TextView

    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) loadSelectedSource(uri)
        else status.text = "No media selected"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        status = TextView(this).apply {
            text = "EXPERIMENTAL WEBVIEW CAMERA LAB • choose an image or video"
            setPadding(16, 12, 16, 12)
        }
        val choose = Button(this).apply {
            text = "Choose replacement image / video"
            setOnClickListener { picker.launch("*/*") }
        }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
        }
        root.addView(status)
        root.addView(choose)
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        web.loadUrl("file:///android_asset/browser_lab.html")
    }

    private fun loadSelectedSource(uri: Uri) {
        try {
            val mime = contentResolver.getType(uri) ?: "application/octet-stream"
            val isVideo = mime.startsWith("video/")
            if (!isVideo && !mime.startsWith("image/")) {
                status.text = "Choose a supported image or video file"
                return
            }
            web.evaluateJavascript(
                "window.setReplacementSource(${JSONObject.quote(uri.toString())}, ${JSONObject.quote(mime)}, $isVideo)",
                null
            )
            status.text = "Replacement source loaded • WebView test page only"
        } catch (e: Exception) {
            status.text = "Could not load source: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    override fun onDestroy() {
        web.stopLoading()
        web.destroy()
        super.onDestroy()
    }
}
