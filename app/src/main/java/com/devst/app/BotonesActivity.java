package com.devst.app;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebView;
import android.widget.Button;
import android.util.Log;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import androidx.appcompat.app.AppCompatActivity;

// Actividad para controlar la excavadora (botones y giroscopio).
public class BotonesActivity extends AppCompatActivity implements SensorEventListener {

    // Configuración de red (IP, Puerto, URL de Stream).
    private static final String NODEMCU_IP = "192.168.1.100";
    private static final int NODEMCU_PORT = 80;
    private static final String STREAM_URL = "http://192.168.1.100:81/stream";

    // Helpers
    private NetworkClient networkClient;
    private WebView webViewCamara;

    // Variables para los sensores y la fusión (filtro).
    private SensorManager sensorManager;
    private Sensor gyroscopeSensor;
    private Sensor accelerometerSensor;
    private final float[] gyroscopeData = new float[3];
    private final float[] accelerometerData = new float[3];
    private float pitch = 0.0f;
    private float roll = 0.0f;
    private static final float ALPHA = 0.98f;
    private long lastUpdateTime = 0;
    private static final float NS2S = 1.0f / 1000000000.0f;
    private long lastCommandTime = 0;
    private static final long COMMAND_INTERVAL_MS = 100; // Enviar 10 veces/seg
    private boolean controlPorBotonActivo = false;


    // Se ejecuta al crear la actividad (en modo horizontal).
    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_botones);

        networkClient = new NetworkClient();

        // Configura el WebView para el stream de video.
        webViewCamara = findViewById(R.id.webViewCamara);
        webViewCamara.getSettings().setJavaScriptEnabled(true);
        webViewCamara.getSettings().setLoadWithOverviewMode(true);
        webViewCamara.getSettings().setUseWideViewPort(true);
        webViewCamara.loadUrl(STREAM_URL);

        // Configura los sensores (Giroscopio y Acelerómetro).
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (gyroscopeSensor == null || accelerometerSensor == null) {
            Log.e("EXCAVADORA", "Faltan sensores de movimiento.");
        }

        // Configura el botón de volver.
        Button btnVolver = findViewById(R.id.btnVolverHomeBotones);
        btnVolver.setOnClickListener(v -> finish());

        // Configura todos los botones de control.
        configurarBoton(R.id.btnAdelante, "MOTOR_FWD", "MOTOR_STOP");
        configurarBoton(R.id.btnAtras, "MOTOR_REV", "MOTOR_STOP");
        configurarBoton(R.id.btnIzquierda, "MOTOR_LEFT", "MOTOR_STOP");
        configurarBoton(R.id.btnDerecha, "MOTOR_RIGHT", "MOTOR_STOP");
        configurarBoton(R.id.btnBrazoArriba, "BRAZO_UP", "BRAZO_STOP");
        configurarBoton(R.id.btnBrazoAbajo, "BRAZO_DOWN", "BRAZO_STOP");
        configurarBoton(R.id.btnPalaAbrir, "PALA_OPEN", "PALA_STOP");
        configurarBoton(R.id.btnPalaCerrar, "PALA_CLOSE", "PALA_STOP");
    }

    // Asigna listeners de "presionar" y "soltar" a los botones.
    @SuppressLint("ClickableViewAccessibility")
    private void configurarBoton(int buttonId, String comandoPresionar, String comandoSoltar) {
        Button boton = findViewById(buttonId);
        boton.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                controlPorBotonActivo = true; // Pausa el giroscopio
                enviarComando(comandoPresionar);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                controlPorBotonActivo = false; // Reanuda el giroscopio
                enviarComando(comandoSoltar);
            }
            return false;
        });
    }

    // Se llama con cada actualización de los sensores.
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, accelerometerData, 0, accelerometerData.length);
        } else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            System.arraycopy(event.values, 0, gyroscopeData, 0, gyroscopeData.length);
        }

        long currentTime = System.currentTimeMillis();
        // Limita la frecuencia de envío y pausa si se usa un botón.
        if ((currentTime - lastCommandTime) < COMMAND_INTERVAL_MS || controlPorBotonActivo) {
            return;
        }

        // Realiza la fusión de sensores (filtro complementario).
        if (lastUpdateTime != 0) {
            final float dT = (event.timestamp - lastUpdateTime) * NS2S;

            pitch += gyroscopeData[1] * dT;
            roll += gyroscopeData[0] * dT;
            float yaw_speed = gyroscopeData[2];

            float accelPitch = (float) Math.atan2(accelerometerData[1],
                    Math.sqrt(accelerometerData[0]*accelerometerData[0] + accelerometerData[2]*accelerometerData[2]));
            float accelRoll = (float) Math.atan2(accelerometerData[0], accelerometerData[2]);

            pitch = pitch * ALPHA + accelPitch * (1 - ALPHA);
            roll = roll * ALPHA + accelRoll * (1 - ALPHA);

            // Convierte a grados para el NodeMCU.
            int pitch_grados = (int) Math.toDegrees(pitch);
            int roll_grados = (int) Math.toDegrees(roll);
            int yaw_velocidad = (int) (Math.toDegrees(yaw_speed) * 10);

            // Construye y envía el comando de movimiento al NodeMCU.
            String comandoExcavadora = roll_grados + "," + pitch_grados + "," + yaw_velocidad;
            enviarComando(comandoExcavadora);
        }

        lastUpdateTime = event.timestamp;
        lastCommandTime = currentTime;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No implementado.
    }

    // Usa el NetworkClient para enviar el comando de texto.
    private void enviarComando(String comando) {
        networkClient.enviarComando(NODEMCU_IP, NODEMCU_PORT, comando);
    }

    // Registra y des-registra los listeners de sensores y pausa el WebView.
    @Override
    protected void onResume() {
        super.onResume();
        webViewCamara.onResume();
        if (gyroscopeSensor != null) {
            sensorManager.registerListener(this, gyroscopeSensor, SensorManager.SENSOR_DELAY_GAME);
        }
        if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        webViewCamara.onPause();
        sensorManager.unregisterListener(this);
    }
}