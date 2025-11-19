package com.devst.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.SeekBar;
import androidx.appcompat.app.AppCompatActivity;

// Actividad para controlar el LED RGB con SeekBars (barras deslizantes).
public class LedControlActivity extends AppCompatActivity {

    // IP y Puerto del NodeMCU.
    private static final String NODEMCU_IP = "192.168.1.100";
    private static final int NODEMCU_PORT = 80;

    // Cliente de red y SeekBars.
    private NetworkClient networkClient;
    private SeekBar seekBarRed, seekBarGreen, seekBarBlue, seekBarIntensity;

    // Almacena los valores actuales
    private int red = 0, green = 0, blue = 0, intensity = 100;

    // Se ejecuta al crear la actividad.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_led_control);

        networkClient = new NetworkClient();

        // Configura el botón de volver.
        Button btnVolver = findViewById(R.id.btnVolverHomeLed);
        btnVolver.setOnClickListener(v -> finish());

        // Referencia las SeekBars.
        seekBarRed = findViewById(R.id.seekBarRed);
        seekBarGreen = findViewById(R.id.seekBarGreen);
        seekBarBlue = findViewById(R.id.seekBarBlue);
        seekBarIntensity = findViewById(R.id.seekBarIntensity);

        // Un solo listener para todas las SeekBars.
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            // Se llama cuando el usuario mueve cualquier barra.
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    actualizarValoresYEnviarComando();
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        // Asigna el listener a todas las barras.
        seekBarRed.setOnSeekBarChangeListener(listener);
        seekBarGreen.setOnSeekBarChangeListener(listener);
        seekBarBlue.setOnSeekBarChangeListener(listener);
        seekBarIntensity.setOnSeekBarChangeListener(listener);
    }

    // Lee el valor de todas las barras y envía el comando de LED.
    private void actualizarValoresYEnviarComando() {
        red = seekBarRed.getProgress();
        green = seekBarGreen.getProgress();
        blue = seekBarBlue.getProgress();
        intensity = seekBarIntensity.getProgress();

        // Formato del comando: "LED1,R,G,B,I"
        String comando = String.format("LED1,%d,%d,%d,%d", red, green, blue, intensity);

        networkClient.enviarComando(NODEMCU_IP, NODEMCU_PORT, comando);
    }
}