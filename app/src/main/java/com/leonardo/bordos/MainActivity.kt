package com.leonardo.bordos

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private var tts: TextToSpeech? = null
    private lateinit var lm: LocationManager
    private var gpsWanted = false
    private var gpsRunning = false

    private val listener = LocationListener { l -> sendPos(l) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("es", "MX")
        }

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        setContentView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(r.url)
        }
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }

    private fun hasLocation() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun js(code: String) = runOnUiThread { web.evaluateJavascript(code, null) }

    private fun sendPos(l: Location) {
        val spd = if (l.hasSpeed()) l.speed.toString() else "null"
        js("window.onNativePos&&onNativePos(${l.latitude},${l.longitude},${l.accuracy},$spd,${System.currentTimeMillis()})")
    }

    @SuppressLint("MissingPermission")
    private fun startUpdates() {
        if (!hasLocation()) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1)
            return
        }
        val gpsOn = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val netOn = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!gpsOn && !netOn) { js("window.onNativeState&&onNativeState('off')"); return }
        if (gpsRunning) return
        // Última ubicación conocida para tener algo de inmediato
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).mapNotNull {
            try { lm.getLastKnownLocation(it) } catch (e: Exception) { null }
        }.maxByOrNull { it.time }?.let { if (System.currentTimeMillis() - it.time < 120_000) sendPos(it) }
        if (gpsOn) lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
        if (netOn) lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 0f, listener, Looper.getMainLooper())
        gpsRunning = true
        js("window.onNativeState&&onNativeState('ok')")
    }

    private fun stopUpdates() {
        lm.removeUpdates(listener)
        gpsRunning = false
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (hasLocation()) { if (gpsWanted) startUpdates() }
        else js("window.onNativeState&&onNativeState('denied')")
    }

    override fun onStart() { super.onStart(); if (gpsWanted && hasLocation()) startUpdates() }
    override fun onStop() { super.onStop(); stopUpdates() }

    inner class Bridge {
        @JavascriptInterface fun startGps() = runOnUiThread { gpsWanted = true; startUpdates() }
        @JavascriptInterface fun stopGps() = runOnUiThread { gpsWanted = false; stopUpdates() }
        @JavascriptInterface fun openSettings() = runOnUiThread {
            val i = if (!hasLocation())
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))
            else Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            startActivity(i)
        }
        @JavascriptInterface fun speak(text: String) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bordo")
        }
        @JavascriptInterface fun vibrate(ms: Long) {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26)
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 150, 400, 150, 400), -1))
            else @Suppress("DEPRECATION") v.vibrate(ms)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else @Suppress("DEPRECATION") super.onBackPressed()
    }

    override fun onDestroy() {
        stopUpdates(); tts?.shutdown(); web.destroy()
        super.onDestroy()
    }
}
