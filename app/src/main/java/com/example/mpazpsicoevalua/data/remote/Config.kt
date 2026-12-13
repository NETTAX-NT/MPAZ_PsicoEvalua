package com.example.mpazpsicoevalua.data.remote

object Config {
    /**
     * Dirección de la API (el servidor de la carpeta /backend, que se conecta a tu MySQL externo).
     *
     *  - Emulador de Android Studio:      http://10.0.2.2:3000
     *  - Celular físico en la misma WiFi: http://IP-DE-TU-PC:3000   (ej: http://192.168.1.50:3000)
     *  - Producción:                      https://tu-dominio.com    (usa siempre HTTPS)
     *
     * Sin barra final.
     */
    const val API_BASE_URL = "http://192.168.1.14:3000"
}
