package com.example.homecam

import android.content.Context

/** Thin wrapper over SharedPreferences. */
class Settings(context: Context) {
    private val p = context.getSharedPreferences("homecam", Context.MODE_PRIVATE)

    var port: Int
        get() = p.getInt("port", 8080)
        set(v) = p.edit().putInt("port", v).apply()
    var user: String
        get() = p.getString("user", "") ?: ""
        set(v) = p.edit().putString("user", v).apply()
    var password: String
        get() = p.getString("password", "") ?: ""
        set(v) = p.edit().putString("password", v).apply()
    var frontCamera: Boolean
        get() = p.getBoolean("front", false)
        set(v) = p.edit().putBoolean("front", v).apply()
    var width: Int
        get() = p.getInt("width", 1280)
        set(v) = p.edit().putInt("width", v).apply()
    var height: Int
        get() = p.getInt("height", 720)
        set(v) = p.edit().putInt("height", v).apply()
    var fps: Int
        get() = p.getInt("fps", 15)
        set(v) = p.edit().putInt("fps", v).apply()
    var quality: Int
        get() = p.getInt("quality", 70)
        set(v) = p.edit().putInt("quality", v).apply()
}
