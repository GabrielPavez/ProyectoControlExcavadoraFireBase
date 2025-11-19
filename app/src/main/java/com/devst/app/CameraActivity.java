package com.devst.app;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.WebView;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

// Actividad que muestra el stream de video de la ESP32-CAM.
public class CameraActivity extends AppCompatActivity {

    // URL del stream y la vista web.
    private static final String STREAM_URL = "http://192.168.1.100:81/stream";
    private WebView webViewStream;

    // Se ejecuta al crear la actividad.
    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        webViewStream = findViewById(R.id.webViewStream);
        Button btnVolver = findViewById(R.id.btnVolverCamera);

        btnVolver.setOnClickListener(v -> finish());

        // Configura el WebView para que cargue la URL del stream.
        webViewStream.getSettings().setJavaScriptEnabled(true);
        webViewStream.getSettings().setLoadWithOverviewMode(true);
        webViewStream.getSettings().setUseWideViewPort(true);

        webViewStream.loadUrl(STREAM_URL);
    }

    // Maneja el ciclo de vida del WebView.
    @Override
    protected void onResume() {
        super.onResume();
        if (webViewStream != null) {
            webViewStream.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webViewStream != null) {
            webViewStream.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webViewStream != null) {
            webViewStream.destroy();
        }
    }
}