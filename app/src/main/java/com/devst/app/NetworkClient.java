package com.devst.app;

import android.util.Log;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Clase Helper para manejar el envío de comandos por red (Socket).
public class NetworkClient {

    private static final String TAG = "NetworkClient";
    // Ejecuta la red en un hilo separado para no bloquear la UI.
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    /**
     * Se conecta al socket, envía el texto y cierra la conexión.
     * @param ip La IP del NodeMCU
     * @param port El puerto del servidor
     * @param comando El comando de texto (ej. "MOTOR_FWD")
     */
    public void enviarComando(String ip, int port, String comando) {
        executorService.submit(() -> {
            try (Socket socket = new Socket(ip, port);
                 OutputStream out = socket.getOutputStream();
                 PrintWriter writer = new PrintWriter(out, true)) {

                // Enviamos el comando
                writer.println(comando);
                Log.d(TAG, "Comando enviado: " + comando);

            } catch (Exception e) {
                Log.e(TAG, "Error al enviar comando: " + e.getMessage());
            }
        });
    }
}