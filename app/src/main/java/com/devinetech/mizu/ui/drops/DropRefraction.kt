package com.devinetech.mizu.ui.drops

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap

/**
 * The legend seen through the water: below the water line the picture wobbles a little, as if
 * through a moving surface. This needs AGSL (Android 13+); older phones get null from [create] and
 * draw the picture plainly, so nothing looks broken there.
 *
 * Drawing reuses one shader and only sets its numbers each frame, so it allocates nothing.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class DropRefraction private constructor(private val shader: RuntimeShader) {
    val brush: Brush = ShaderBrush(shader)

    /** The picture is drawn into ([left], [top], [width], [height]); [image] is its size in pixels. */
    fun update(left: Float, top: Float, width: Float, height: Float, imageWidth: Int, imageHeight: Int, time: Float, amp: Float) {
        shader.setFloatUniform("origin", left, top)
        shader.setFloatUniform("scale", imageWidth / width, imageHeight / height)
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("amp", amp)
    }

    companion object {
        // Two slow sine waves across the picture: a gentle sideways sway and a smaller bob.
        private const val SOURCE = """
            uniform shader image;
            uniform float2 origin;
            uniform float2 scale;
            uniform float time;
            uniform float amp;

            half4 main(float2 p) {
                float2 q = p - origin;
                float dx = sin(q.y * 0.045 + time * 2.2) * amp + sin(q.y * 0.11 - time * 1.4) * amp * 0.4;
                float dy = cos(q.x * 0.05 + time * 1.8) * amp * 0.6;
                return image.eval((q + float2(dx, dy)) * scale);
            }
        """

        fun build(image: ImageBitmap): DropRefraction {
            val shader = RuntimeShader(SOURCE)
            shader.setInputShader("image", BitmapShader(image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
            return DropRefraction(shader)
        }
    }
}

/** A refraction for [image] on Android 13+, or null (older phones, or a driver that refuses shaders). */
fun dropRefraction(image: ImageBitmap?): DropRefraction? {
    if (image == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    // Never crash over a ripple.
    return runCatching { DropRefraction.build(image) }.getOrNull()
}
