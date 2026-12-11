package com.example.mascotamusical

import android.content.Context
import android.content.SharedPreferences

/** Cómo querés que se vea tu mascota. */
object MascotPrefs {
    const val FILE = "mascot_prefs"
    private const val K_COLOR = "color"
    private const val K_ACCESSORY = "accessory"
    private const val K_SIZE = "size"
    private const val K_NAME = "name"

    val COLORS = intArrayOf(
        0xFF7C4DFF.toInt(), // violeta
        0xFFFF6E9C.toInt(), // rosa
        0xFF26A69A.toInt(), // turquesa
        0xFFFFA726.toInt(), // naranja
        0xFF42A5F5.toInt(), // celeste
        0xFFEF5350.toInt(), // rojo
        0xFF66BB6A.toInt(), // verde
        0xFF8D6E63.toInt()  // marrón
    )

    enum class Accessory(val label: String) {
        AURICULARES("Auriculares"),
        GORRA("Gorra"),
        ANTEOJOS("Anteojos"),
        MONIO("Moño"),
        NINGUNO("Ninguno")
    }

    enum class Size(val label: String, val dp: Int) {
        CHICO("Chico", 64),
        MEDIANO("Mediano", 84),
        GRANDE("Grande", 110)
    }

    fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun color(ctx: Context): Int = prefs(ctx).getInt(K_COLOR, COLORS[0])

    fun setColor(ctx: Context, color: Int) {
        prefs(ctx).edit().putInt(K_COLOR, color).apply()
    }

    fun accessory(ctx: Context): Accessory =
        try {
            Accessory.valueOf(prefs(ctx).getString(K_ACCESSORY, Accessory.AURICULARES.name)!!)
        } catch (e: Exception) {
            Accessory.AURICULARES
        }

    fun setAccessory(ctx: Context, value: Accessory) {
        prefs(ctx).edit().putString(K_ACCESSORY, value.name).apply()
    }

    fun size(ctx: Context): Size =
        try {
            Size.valueOf(prefs(ctx).getString(K_SIZE, Size.MEDIANO.name)!!)
        } catch (e: Exception) {
            Size.MEDIANO
        }

    fun setSize(ctx: Context, value: Size) {
        prefs(ctx).edit().putString(K_SIZE, value.name).apply()
    }

    fun name(ctx: Context): String =
        prefs(ctx).getString(K_NAME, "")?.trim().orEmpty().ifBlank { "Tu mascota" }

    fun rawName(ctx: Context): String = prefs(ctx).getString(K_NAME, "") ?: ""

    fun setName(ctx: Context, value: String) {
        prefs(ctx).edit().putString(K_NAME, value.trim().take(20)).apply()
    }
}
