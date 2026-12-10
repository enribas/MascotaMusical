package com.example.mascotamusical

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.net.HttpURLConnection
import java.net.URL

/** Descarga imágenes de internet (con memoria para no bajar la misma dos veces). */
object ImageLoader {
    private val cache = LruCache<String, Bitmap>(60)

    /** Llamar desde un hilo de fondo (Dispatchers.IO). */
    fun download(url: String): Bitmap? {
        cache.get(url)?.let { return it }
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            try {
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                if (bmp != null) cache.put(url, bmp)
                bmp
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}
