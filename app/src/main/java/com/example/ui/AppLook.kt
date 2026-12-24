package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import dev.sharknado55.serenitykit.Frost
import dev.sharknado55.serenitykit.Kit
import dev.sharknado55.serenitykit.Look
import dev.sharknado55.serenitykit.Scene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/** What the panels are made of. The names are saved. */
enum class GlassKind { Frosted, Liquid, Off }

/** The look of USB Studio: purple, on a picture the app draws itself. Only the kind of glass can be chosen. */
class AppLook(context: Context) : Look {
    private val saved = context.getSharedPreferences("look", Context.MODE_PRIVATE)
    private var scene by mutableStateOf<Scene?>(null)
    private var made: Any? = null

    private var kindNow by mutableStateOf(
        GlassKind.entries.firstOrNull { it.name == saved.getString("glass", null) } ?: GlassKind.Liquid
    )

    /** Phones that can't draw liquid glass get frosted glass until something else is chosen. */
    var kind: GlassKind
        get() = kindNow
        set(value) {
            kindNow = value
            saved.edit().putString("glass", value.name).apply()
        }

    override val glass get() = kind != GlassKind.Off
    override val liquid get() = kind == GlassKind.Liquid
    override val accent get() = Purple
    override val frost get() = scene?.frost
    override val clear get() = scene?.clear

    /** The picture itself, which covers the whole screen. */
    var picture by mutableStateOf<Shader?>(null)
        private set

    /** Makes the picture and the glass for a screen of this size, unless they are there already. */
    suspend fun prepare(width: Int, height: Int) {
        val key = Triple(width, height, Kit.liquid)
        if (width <= 0 || height <= 0 || !glass || made == key) return
        val liquid = Kit.liquid
        val (shader, fresh) = withContext(Dispatchers.Default) {
            val half = draw(max(1, width / 2), max(1, height / 2))
            val shader = BitmapShader(half, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setScale(width / half.width.toFloat(), height / half.height.toFloat()) })
            }
            shader to Frost.make(width, height, listOf(NIGHT), liquid, picture = ::draw)
        }
        picture = shader
        scene = fresh
        made = key
    }

    private companion object {
        const val NIGHT = 0xFF1A0F38.toInt()

        /** Purple discs that are lit on one side and lost in the dark on the other. The lit rims give liquid glass something to bend. */
        fun draw(w: Int, h: Int): Bitmap {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
            paint.shader = LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(0xFF24124F.toInt(), 0xFF130A2B.toInt(), 0xFF1B1048.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawPaint(paint)
            val size = max(w, h).toFloat()
            fun disc(x: Float, y: Float, r: Float, colour: Int, fromX: Float, fromY: Float) {
                val cx = x * w
                val cy = y * h
                val radius = r * size
                paint.shader = LinearGradient(
                    cx + fromX * radius, cy + fromY * radius, cx - fromX * radius * 0.7f, cy - fromY * radius * 0.7f,
                    colour, colour and 0xFFFFFF, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(cx, cy, radius, paint)
            }
            disc(0.95f, 0.02f, 0.27f, 0xE67440D6.toInt(), -0.5f, 0.86f)
            disc(-0.05f, 0.40f, 0.25f, 0xD94A2AB8.toInt(), 0.94f, -0.34f)
            disc(1.05f, 0.66f, 0.24f, 0xD98A3AA8.toInt(), -0.90f, -0.42f)
            disc(0.22f, 1.02f, 0.26f, 0xD93D2BB0.toInt(), 0.30f, -0.95f)
            return bitmap
        }
    }
}

val Purple = Color(0xFFC4A3FF)

/** Whatever erases or overwrites. */
val Danger = Color(0xFFD32F49)
/** Behind the words of a warning. */
val DangerPanel = Color(0xFF9E1C36)
/** For words and signs in red, which would be too dark in [Danger]. */
val DangerInk = Color(0xFFFFB3BD)

/** The look the kit was given in [com.example.UsbStudioApplication]. */
val appLook get() = Kit.look as AppLook
